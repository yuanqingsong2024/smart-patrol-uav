package com.smartpatrol.cloud.application;

public record CloudHttpResult(
    int statusCode,
    String body
) {
}
