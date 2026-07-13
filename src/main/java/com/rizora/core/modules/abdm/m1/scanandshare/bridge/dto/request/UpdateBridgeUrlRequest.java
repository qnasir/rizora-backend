package com.rizora.core.modules.abdm.m1.scanandshare.bridge.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/**
 * Where ABDM should send its callbacks.
 * <p>
 * <strong>This is the address ABDM will call <em>you</em> on.</strong> Every asynchronous reply in the
 * data-flow APIs — consent notifications, care-context links, the answer to a discovery — arrives at this
 * URL. Point it somewhere wrong and ABDM's calls do not fail loudly; they simply go somewhere else, and
 * your integration looks like it is being ignored.
 */
@Getter
@Setter
public class UpdateBridgeUrlRequest {

    /**
     * The base URL ABDM will call back on. Yours, publicly reachable, and HTTPS in anything but a sandbox.
     * <p>
     * We check it is a URL and nothing more. Whether it is <em>your</em> URL, whether it is reachable, and
     * whether the certificate is valid are all things only ABDM's first callback will tell you.
     */
    @NotBlank(message = "url is required — the address ABDM will send its callbacks to")
    @Pattern(
            regexp = "^https?://.+",
            message = "url must be an absolute http(s) URL — ABDM calls it from the outside"
    )
    private String url;
}
