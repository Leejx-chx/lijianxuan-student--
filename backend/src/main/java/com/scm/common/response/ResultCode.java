package com.scm.common.response;

import lombok.Getter;

/**
 * 统一业务状态码定义。
 *
 * <p>区间约定：0 成功；1xxx 通用/参数；2xxx 认证与权限；3xxx 供应商；
 * 4xxx 合同；5xxx AI 服务；9xxx 系统级错误。</p>
 */
@Getter
public enum ResultCode {

    SUCCESS(0, "操作成功"),

    // 通用 / 参数
    BAD_REQUEST(1001, "请求参数错误"),
    NOT_FOUND(1002, "资源不存在"),
    PARAM_VALIDATE_FAILED(1003, "参数校验失败"),

    // 认证与权限
    UNAUTHORIZED(2001, "未登录或登录已失效"),
    LOGIN_FAILED(2002, "用户名或密码错误"),
    FORBIDDEN(2003, "无权限访问"),
    ACCOUNT_FROZEN(2004, "账号已被冻结"),

    // 供应商
    SUPPLIER_ALREADY_EXISTS(3001, "该供应商已存在，请勿重复创建"),

    // 合同
    CONTRACT_SUPPLIER_REQUIRED(4001, "请选择此合同关联的供应商"),

    // AI 服务
    AI_SERVICE_UNAVAILABLE(5001, "AI 服务暂不可用，已转入人工处理流程"),

    // 系统级
    SYSTEM_ERROR(9999, "系统繁忙，请稍后再试");

    private final int code;
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
