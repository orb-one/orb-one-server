#Requires -Version 7.0
$ErrorActionPreference = 'Stop'
$release = Join-Path $PSScriptRoot 'production-release.ps1'
$sha = '57e6aa6b1dce2cadd52264be5af547493677b170'

function Reset-Scenario {
    $script:state = @{
        version = '0.3.10'; excluded = @(); ci = 'success'; enabled = 'true'
        remote = 'https://github.com/orb-one/orb-one-server.git'; published = $null; local = $false
        remoteChanged = $false; masterLookups = 0
        rules = @(@{ type = 'branch'; name = 'master'; id = 1 }, @{ type = 'tag'; name = 'v0.3.5'; id = 2 })
        writes = [Collections.Generic.List[string]]::new()
    }
}

# Shadow the native commands for every case; no repository or GitHub state is changed.
function git {
    $global:LASTEXITCODE = 0
    switch -Regex ($args -join ' ') {
        '^remote get-url ' { $state.remote; break }
        '^ls-remote --heads ' {
            $state.masterLookups++
            $value = if ($state.remoteChanged -and $state.masterLookups -gt 1) { 'a' * 40 } else { $sha }
            "$value`trefs/heads/master"; break
        }
        '^ls-remote --tags ' {
            if ($state.published) { "$sha`trefs/tags/$($state.published)^{}" }; break
        }
        '^show .*:scripts/production-release-policy.json$' {
            @{ minimumExclusiveVersion = '0.3.5'; excludedTags = $state.excluded } | ConvertTo-Json -Compress; break
        }
        '^show .*:pom.xml$' { "<project><version>$($state.version)</version></project>"; break }
        '^tag --list ' { if ($state.local) { $args[-1] }; break }
        '^tag -a ' { $state.local = $true; $state.writes.Add("local tag $($args[2])"); break }
        '^rev-parse ' { $sha; break }
        '^push --no-follow-tags origin refs/tags/[^:]+:refs/tags/[^:]+$' {
            $state.published = $args[-1].Split(':')[0].Substring(10)
            $state.writes.Add("pushed $($state.published)"); break
        }
        default { throw "Unexpected git command: $($args -join ' ')" }
    }
}

function gh {
    $global:LASTEXITCODE = 0
    switch -Regex ($args -join ' ') {
        '^run list .*--workflow ci.yml --event push --branch master --commit [0-9a-f]{40} ' {
            $run = @{ headSha = $sha; headBranch = 'master'; event = 'push'; status = 'completed'
                conclusion = $state.ci; url = 'https://github.com/orb-one/orb-one-server/actions/runs/1' }
            ConvertTo-Json -InputObject @($run) -Compress; break
        }
        '^api .*--paginate --slurp .*deployment-branch-policies$' {
            ConvertTo-Json -InputObject @(@{ branch_policies = $state.rules }) -Depth 5 -Compress; break
        }
        '^api .*--method POST .*deployment-branch-policies -f name=(\S+) -f type=tag ' {
            $tag = $Matches[1]
            $state.rules += @{ type = 'tag'; name = $tag; id = 3 }
            $state.writes.Add("allowed $tag"); $tag; break
        }
        '^api .*--method DELETE .*deployment-branch-policies/([0-9]+)$' {
            $id = [int]$Matches[1]
            $state.writes.Add("deleted rule $id")
            $state.rules = @($state.rules | Where-Object id -NE $id); break
        }
        '^api .*environments/production/variables/PRODUCTION_HOSTED_DEPLOY_ENABLED$' {
            @{ value = $state.enabled } | ConvertTo-Json -Compress; break
        }
        '^api .*environments/production$' { '{"deployment_branch_policy":{"custom_branch_policies":true}}'; break }
        default { throw "Unexpected gh command: $($args -join ' ')" }
    }
}

function Assert-Writes([string] $Expected = '') {
    $actual = $state.writes -join '; '
    if ($actual -cne $Expected) { throw "Unexpected writes: '$actual'. Expected '$Expected'." }
}

function Assert-Rejected([string] $Message, [scriptblock] $Action) {
    try { & $Action | Out-Null }
    catch {
        if ($_.Exception.Message -notlike "*$Message*") { throw }
        Assert-Writes
        return
    }
    throw "Expected rejection: $Message"
}

Reset-Scenario
& $release -Tag 'v0.3.10' | Out-Null
Assert-Writes
& $release -Tag 'v0.3.10' -Apply -WhatIf | Out-Null
Assert-Writes
& $release -Tag 'v0.3.10' -Apply -Confirm:$false | Out-Null
Assert-Writes 'local tag v0.3.10; allowed v0.3.10; pushed v0.3.10'

Reset-Scenario
Assert-Rejected 'without leading zeroes' { & $release -Tag 'v0.3.010' -Apply }
Assert-Rejected 'does not exceed' { & $release -Tag 'v0.3.5' -Apply }
Assert-Rejected 'does not exceed' { & $release -Tag 'v0.2.100' -Apply }
Assert-Rejected 'must match the Maven version' { & $release -Tag 'v0.3.9' -Apply }
$state.excluded = @('v0.3.10')
Assert-Rejected 'blocked by' { & $release -Tag 'v0.3.10' -Apply }

Reset-Scenario
$state.ci = 'failure'
Assert-Rejected 'latest Server CI run' { & $release -Tag 'v0.3.10' -Apply }
$state.ci = 'success'
$state.enabled = 'false'
Assert-Rejected 'not true' { & $release -Tag 'v0.3.10' -Apply }

Reset-Scenario
$state.published = 'v0.3.10'
Assert-Rejected 'already exists' { & $release -Tag 'v0.3.10' -Apply }
$state.published = $null
$state.remoteChanged = $true
$state.masterLookups = 0
Assert-Rejected 'Remote master changed' { & $release -Tag 'v0.3.10' -Apply -Confirm:$false }

Reset-Scenario
$state.rules += @{ type = 'tag'; name = 'v0.*.*'; id = 3 }
Assert-Rejected 'non-exact tag rule' { & $release -Tag 'v0.3.10' -Apply }
$state.remote = 'https://github.com/other/repository.git'
Assert-Rejected 'origin must fetch from and push only to' { & $release -Tag 'v0.3.10' -Apply }

Reset-Scenario
$state.published = 'v0.3.8'
$state.rules += @{ type = 'tag'; name = 'v0.3.8'; id = 3 }
Assert-Rejected 'must be in master' { & $release -Tag 'v0.3.8' -RevokeExcluded -Apply }
$state.excluded = @('v0.3.8')
& $release -Tag 'v0.3.8' -RevokeExcluded | Out-Null
Assert-Writes
& $release -Tag 'v0.3.8' -RevokeExcluded -Apply -Confirm:$false | Out-Null
Assert-Writes 'deleted rule 3'
if ($state.published -ne 'v0.3.8' -or ($state.rules.name -join ',') -ne 'master,v0.3.5') {
    throw 'Revocation must preserve the Git tag, branch rule and rollback rule.'
}

'Production release tool tests passed.'
