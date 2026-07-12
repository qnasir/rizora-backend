package com.rizora.core.common.http;

import com.rizora.core.common.exception.InvalidRequestException;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/**
 * Resolves {@link SessionToken} and {@link AbhaToken} parameters from their headers.
 * <p>
 * The point of doing this here rather than with {@code @RequestHeader @NotBlank} on each controller:
 * a bean-validation failure would report the <em>Java parameter</em> name, so a caller who forgot a
 * header would be told that "sessionToken" is blank — a field they never sent and cannot find in our
 * docs. This names the header they actually got wrong, and says where to get its value.
 */
@Component
public class TokenHeaderArgumentResolver implements HandlerMethodArgumentResolver {

    @Override
    public boolean supportsParameter(MethodParameter parameter) {

        if (!String.class.equals(parameter.getParameterType())) {
            return false;
        }

        return parameter.hasParameterAnnotation(SessionToken.class)
                || parameter.hasParameterAnnotation(AbhaToken.class);
    }

    @Override
    public String resolveArgument(
            MethodParameter parameter,
            ModelAndViewContainer modelAndViewContainer,
            NativeWebRequest webRequest,
            WebDataBinderFactory binderFactory
    ) {

        boolean isSessionToken = parameter.hasParameterAnnotation(SessionToken.class);

        String header = isSessionToken ? AbdmHeaders.SESSION_TOKEN : AbdmHeaders.ABHA_TOKEN;
        String origin = isSessionToken
                ? "send the accessToken from POST /api/v1/session/token"
                : "send the citizen's token, returned when their ABHA was created";

        String value = webRequest.getHeader(header);

        if (!StringUtils.hasText(value)) {
            throw new InvalidRequestException(header, "is required — " + origin);
        }

        return value.trim();
    }
}
