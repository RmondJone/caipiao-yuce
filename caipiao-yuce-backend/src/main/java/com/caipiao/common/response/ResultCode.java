package com.caipiao.common.response;

import lombok.Getter;

@Getter
public enum ResultCode {
    SUCCESS(200, "操作成功"),
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未授权访问"),
    FORBIDDEN(403, "无权访问此资源"),
    NOT_FOUND(404, "请求资源不存在"),
    INTERNAL_SERVER_ERROR(500, "系统内部繁忙，请稍后再试"),

    LOTTERY_TYPE_NOT_SUPPORTED(1001, "不支持的彩票类型"),
    LOTTERY_NUMBER_INVALID(1002, "号码格式不正确"),
    LOTTERY_DRAW_NOT_FOUND(1003, "未找到对应期号的开奖结果，请先同步开奖数据"),
    LOTTERY_SYNC_FAILED(1004, "开奖数据同步失败"),
    LLM_DECISION_ERROR(1005, "大模型返回内容解析异常"),

    AUTH_ALREADY_INITIALIZED(4001, "系统管理员已初始化，禁止重复设置"),
    AUTH_INVALID_CREDENTIALS(4002, "用户名或密码错误"),
    AUTH_TOO_MANY_ATTEMPTS(4003, "失败次数过多，请稍后再试"),
    AUTH_2FA_INVALID(4004, "动态验证码错误或已过期"),
    AUTH_TOKEN_EXPIRED(401, "登录状态已过期，请重新登录");

    private final int code;
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
