package com.caipiao.controller;

import com.caipiao.common.response.Result;
import com.caipiao.common.security.AuthPrincipal;
import com.caipiao.domain.dto.number.DeleteUserNumberParamDto;
import com.caipiao.domain.dto.number.SaveUserNumberParamDto;
import com.caipiao.domain.dto.number.UserNumberListParamDto;
import com.caipiao.domain.dto.number.UserNumberListResponseDto;
import com.caipiao.domain.dto.number.UserNumberResponseDto;
import com.caipiao.service.UserNumberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "用户号码簿接口")
@RestController
@RequestMapping("/api/number")
@RequiredArgsConstructor
public class AppNumberController {

    private final UserNumberService userNumberService;

    @Operation(summary = "保存一组常用号码")
    @PostMapping("/save")
    public Result<UserNumberResponseDto> save(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody SaveUserNumberParamDto param
    ) {
        return Result.success(userNumberService.save(principal.getUserId(), param));
    }

    @Operation(summary = "分页查询我的号码簿")
    @PostMapping("/list")
    public Result<UserNumberListResponseDto> list(
            @AuthenticationPrincipal AuthPrincipal principal,
            @RequestBody(required = false) UserNumberListParamDto param
    ) {
        UserNumberListParamDto effective = param != null ? param : new UserNumberListParamDto();
        return Result.success(userNumberService.list(principal.getUserId(), effective));
    }

    @Operation(summary = "删除号码簿记录")
    @PostMapping("/delete")
    public Result<Void> delete(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody DeleteUserNumberParamDto param
    ) {
        userNumberService.delete(principal.getUserId(), param.getId());
        return Result.success();
    }
}
