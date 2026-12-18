package com.liftr.common.web;

import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.time.DateTimeException;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** Turns the X-Timezone header into a ZoneId for parameters marked @ClientZone. */
public class ClientZoneResolver implements HandlerMethodArgumentResolver {

    public static final String HEADER = "X-Timezone";

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(ClientZone.class) && parameter.getParameterType() == ZoneId.class;
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mav,
                                  NativeWebRequest request, WebDataBinderFactory binderFactory) {
        String header = request.getHeader(HEADER);
        if (header == null || header.isBlank()) {
            return ZoneOffset.UTC;
        }
        try {
            return ZoneId.of(header.trim());
        } catch (DateTimeException e) {
            return ZoneOffset.UTC;
        }
    }
}
