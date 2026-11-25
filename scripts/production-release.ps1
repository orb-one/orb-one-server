#Requires -Version 7.0
[CmdletBinding(SupportsShouldProcess, ConfirmImpact = 'Medium')]
param(
    [Parameter(Mandatory)]
    [string] $Tag,
    [switch] $Apply,
    [switch] $RevokeExcluded
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$repository = 'orb-one/orb-one-server'
$environmentPath = "repos/$repository/environments/production"
$policyPath = "$environmentPath/deployment-branch-policies"
$versionPattern = '(?:0|[1-9][0-9]*)\.(?:0|[1-9][0-9]*)\.(?:0|[1-9][0-9]*)'

function Invoke-Checked {
    param([string] $Tool, [string[]] $Arguments)
    $result = & $Tool @Arguments
    if ($LASTEXITCODE -ne 0) {
        throw "$Tool $($Arguments[0]) failed (exit $LASTEXITCODE)."
    }
    $result
}

function Get-MasterSha {
    $ref = Invoke-Checked git @('ls-remote', '--heads', 'origin', 'refs/heads/master')
    if (@($ref).Count -ne 1 -or $ref -cnotmatch '^([0-9a-f]{40})\s+refs/heads/master$') {
        throw 'Could not resolve exactly one remote master commit.'
    }
    $Matches[1]
}

function Get-TagRules {
    $pages = Invoke-Checked gh @('api', '--hostname', 'github.com', '--paginate', '--slurp', $policyPath) |
        Out-String | ConvertFrom-Json -NoEnumerate
    foreach ($page in $pages) {
        foreach ($rule in $page.branch_policies) {
            if ($rule.type -ceq 'tag') { $rule }
        }
    }
}

if ($Tag -cnotmatch "^v$versionPattern`$") {
    throw 'Provide a stable release tag in the form vX.Y.Z, without leading zeroes.'
}
$version = [version]::Parse($Tag.Substring(1))
$acceptedRemote = '^(?:https://github\.com/|git@github\.com:|ssh://git@github\.com/)orb-one/orb-one-server(?:\.git)?$'
foreach ($options in @(@('--all'), @('--push', '--all'))) {
    $urls = @(Invoke-Checked git (@('remote', 'get-url') + $options + 'origin'))
    if ($urls.Count -ne 1 -or $urls[0] -notmatch $acceptedRemote) {
        throw 'origin must fetch from and push only to orb-one/orb-one-server on GitHub.'
    }
}

$sha = Get-MasterSha
# Read the policy from the current remote master commit, not editable working-tree files.
$policy = Invoke-Checked git @('show', "${sha}:scripts/production-release-policy.json") |
    Out-String | ConvertFrom-Json -AsHashtable
if ($policy.minimumExclusiveVersion -cnotmatch "^$versionPattern`$" -or
    $policy.excludedTags -isnot [array] -or
    @($policy.excludedTags | Where-Object { $_ -isnot [string] -or $_ -cnotmatch "^v$versionPattern`$" }).Count) {
    throw 'Invalid production release policy on master.'
}
$excluded = $policy.excludedTags -ccontains $Tag
if ($RevokeExcluded) {
    if (-not $excluded) { throw "$Tag must be in master's excludedTags before revocation." }
} else {
    if ($version -le [version]::Parse($policy.minimumExclusiveVersion)) {
        throw "$Tag does not exceed v$($policy.minimumExclusiveVersion)."
    }
    if ($excluded) { throw "$Tag is blocked by master's excludedTags." }

    [xml] $pom = Invoke-Checked git @('show', "${sha}:pom.xml") | Out-String
    if ($pom.project.version -cne $version.ToString()) { throw 'Tag must match the Maven version on master.' }

    $ci = Invoke-Checked gh @('run', 'list', '--repo', "github.com/$repository",
        '--workflow', 'ci.yml', '--event', 'push', '--branch', 'master', '--commit', $sha,
        '--limit', '1', '--json', 'headSha,headBranch,event,status,conclusion,url') |
        Out-String | ConvertFrom-Json -NoEnumerate
    if ($ci.Count -ne 1 -or $ci[0].headSha -cne $sha -or $ci[0].headBranch -cne 'master' -or
        $ci[0].event -cne 'push' -or $ci[0].status -cne 'completed' -or $ci[0].conclusion -cne 'success') {
        throw 'The latest Server CI run for this master commit must have succeeded.'
    }
    "Verified master CI: $($ci[0].url)"

    $enabled = Invoke-Checked gh @('api', '--hostname', 'github.com', "$environmentPath/variables/PRODUCTION_HOSTED_DEPLOY_ENABLED") |
        Out-String | ConvertFrom-Json
    if ($enabled.value -cne 'true') { throw 'PRODUCTION_HOSTED_DEPLOY_ENABLED is not true.' }
}

$environment = Invoke-Checked gh @('api', '--hostname', 'github.com', $environmentPath) |
    Out-String | ConvertFrom-Json
if ($environment.deployment_branch_policy.custom_branch_policies -ne $true) {
    throw 'The production environment must use selected branch and tag rules.'
}
$tagRules = @(Get-TagRules)
if (@($tagRules | Where-Object { $_.name -cnotmatch "^v$versionPattern`$" }).Count) {
    throw 'Production has a non-exact tag rule; review it before changing release access.'
}
$rule = $tagRules | Where-Object name -CEQ $Tag

if ($RevokeExcluded) {
    if (-not $rule) { "$Tag already has no production allow rule."; return }
    if (-not $Apply) { "Preview: remove only the production rule for $Tag; keep the Git tag."; return }
    if ($PSCmdlet.ShouldProcess("production tag $Tag", 'Revoke')) {
        if ((Get-MasterSha) -cne $sha) { throw 'Remote master changed; rerun preflight.' }
        Invoke-Checked gh @('api', '--hostname', 'github.com', '--method', 'DELETE', "$policyPath/$($rule.id)")
        if (Get-TagRules | Where-Object name -CEQ $Tag) { throw 'The production tag rule still exists.' }
        "Revoked production access for $Tag. The Git tag was retained."
    }
    return
}

$ref = "refs/tags/$Tag"
$remoteTag = @(Invoke-Checked git @('ls-remote', '--tags', 'origin', $ref, "$ref^{}"))
if ($remoteTag.Count) { throw "Remote tag $Tag already exists. Inspect the existing deployment run instead of pushing again." }
$localTag = Invoke-Checked git @('tag', '--list', $Tag)
if ($localTag -and (Invoke-Checked git @('rev-parse', "$ref^{commit}")) -cne $sha) {
    throw "Local tag $Tag points to a different commit."
}

if (-not $Apply) {
    "Preview: allow only $Tag in production and push it at $sha."
    return
}
if ($PSCmdlet.ShouldProcess("$Tag at $sha", 'Allow tag and trigger production deployment')) {
    if ((Get-MasterSha) -cne $sha) { throw 'Remote master changed; rerun preflight.' }
    if (-not $localTag) { Invoke-Checked git @('tag', '-a', $Tag, $sha, '-m', "Orb-One $Tag") }
    if (-not $rule) {
        Invoke-Checked gh @('api', '--hostname', 'github.com', '--method', 'POST', $policyPath,
            '-f', "name=$Tag", '-f', 'type=tag', '--jq', '.name')
    }
    if (-not (Get-TagRules | Where-Object name -CEQ $Tag)) { throw 'The exact production tag rule was not confirmed.' }
    # Push precisely one ref: do not publish other tags configured by push.followTags.
    Invoke-Checked git @('push', '--no-follow-tags', 'origin', "${ref}:${ref}")
    $published = @(Invoke-Checked git @('ls-remote', '--tags', 'origin', $ref, "$ref^{}"))
    if ($published -cnotcontains "$sha`t$ref^{}" -and $published -cnotcontains "$sha`t$ref") {
        throw 'Could not verify the published tag commit. Check GitHub before retrying.'
    }
    "$Tag was pushed. Check the production-deploy-hosted workflow for the rollout result."
}
