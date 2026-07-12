package com.rizora.core.common.http;

import org.springframework.http.MediaType;

/**
 * A response from ABDM that is not JSON — so far, only the ABHA card, which comes back as an image.
 *
 * @param content     the bytes exactly as ABDM sent them, never decoded to text
 * @param contentType what ABDM said they are; ABDM has served the card as PNG, but we relay
 *                    whatever they declare rather than assuming
 */
public record AbdmBinaryResponse(byte[] content, MediaType contentType) {
}
