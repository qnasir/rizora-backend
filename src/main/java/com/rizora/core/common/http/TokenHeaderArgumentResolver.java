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
 * Resolves {@link SessionToken}, {@link AbhaToken} and {@link TransactionToken} parameters from their
 * headers.
 * <p>
 * The point of doing this here rather than with {@code @RequestHeader @NotBlank} on each controller:
 * a bean-validation failure would report the <em>Java parameter</em> name, so a caller who forgot a
 * header would be told that "sessionToken" is blank — a field they never sent and cannot find in our
 * docs. This names the header they actually got wrong, and says where to get its value.
 * <p>
 * That last part matters most for the transaction token, which is the one a caller is likeliest to have
 * confused with the ABHA token: both arrive from ABDM in a field called {@code token}. So its message
 * does not just say where to get it — it says which of the two we mean.
 */
@Component
public class TokenHeaderArgumentResolver implements HandlerMethodArgumentResolver {

    @Override
    public boolean supportsParameter(MethodParameter parameter) {

        if (!String.class.equals(parameter.getParameterType())) {
            return false;
        }

        return parameter.hasParameterAnnotation(SessionToken.class)
                || parameter.hasParameterAnnotation(AbhaToken.class)
                || parameter.hasParameterAnnotation(TransactionToken.class)
                || parameter.hasParameterAnnotation(RefreshToken.class);
    }

    @Override
    public String resolveArgument(
            MethodParameter parameter,
            ModelAndViewContainer modelAndViewContainer,
            NativeWebRequest webRequest,
            WebDataBinderFactory binderFactory
    ) {

        String header = headerFor(parameter);
        String value = webRequest.getHeader(header);

        if (!StringUtils.hasText(value)) {
            throw new InvalidRequestException(header, "is required — " + originOf(header));
        }

        return value.trim();
    }

    private String headerFor(MethodParameter parameter) {

        if (parameter.hasParameterAnnotation(SessionToken.class)) {
            return AbdmHeaders.SESSION_TOKEN;
        }

        if (parameter.hasParameterAnnotation(AbhaToken.class)) {
            return AbdmHeaders.ABHA_TOKEN;
        }

        if (parameter.hasParameterAnnotation(RefreshToken.class)) {
            return AbdmHeaders.REFRESH_TOKEN;
        }

        return AbdmHeaders.TRANSACTION_TOKEN;
    }

    private String originOf(String header) {

        return switch (header) {
            case AbdmHeaders.SESSION_TOKEN -> "send the accessToken from POST /api/v1/session/token";
            case AbdmHeaders.ABHA_TOKEN ->
                    "send the citizen's token, returned when their ABHA was created or verified";
            case AbdmHeaders.REFRESH_TOKEN ->
                    "send the citizen's refreshToken — ABDM returns it beside their token when they log in,"
                            + " under that name. It is not the token itself, and this endpoint does not"
                            + " want the token: a refresh is what you reach for once the token has expired";
            default -> "send the token returned by POST /api/v1/abha/verification/mobile/verify."
                    + " That is the login-in-progress token, not the citizen's ABHA token — a mobile"
                    + " number can belong to several ABHAs, and this call is what says which one";
        };
    }
}
