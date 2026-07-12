package com.orbone.server.group.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 디버그 전용 임시 컨트롤러.
 *
 * POST /groups 요청의 body가 실제로 서버에 어떻게 도착하는지 확인하기 위한 용도.
 * GroupCreateRequest(record)로 바로 받지 않고, 순수 문자열(String)로 받아서
 * "받은 그대로"를 화면에 찍어본다.
 *
 * - 여기서 우리가 보낸 JSON이 그대로 보이면: 문제는 GroupCreateRequest(record) 매핑 쪽에 있는 것.
 * - 여기서도 빈 문자열이거나 이상한 값이 나오면: 문제는 record와 무관하게, 그 전 단계(필터, 네트워크 등)에서
 *   body 자체가 사라지고 있는 것.
 *
 * 원인 파악이 끝나면 이 클래스는 삭제할 것.
 */
@RestController
public class DebugEchoController {

    @PostMapping("/debug/echo")
    public String echo(@RequestBody String rawBody) {
        System.out.println("========== [DEBUG] 받은 원본 body ==========");
        System.out.println(rawBody);
        System.out.println("=============================================");
        return "받은 body 길이: " + rawBody.length() + " / 내용: " + rawBody;
    }
}
