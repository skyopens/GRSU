package com.grsu.grsu_graduation.common;

// 接口返回的状态码，序列化成字符串给前端判断用。
public enum StatusCode {
    // 成功
    OKAY,
    // 参数不合法，返回400
    BAD_REQUEST,
    // 数据不存在，返回404
    DATA_NOT_FOUND,
    // 页码超过总页数，但请求本身合法，仍返回200
    PAGE_OUT_OF_RANGE,
    // 没带token、token无效或已过期，返回401
    UNAUTHORIZED,
    // 登录了但没有权限调这个接口，返回403
    FORBIDDEN,
    // 服务端出错，返回500
    INTERNAL_ERROR
}