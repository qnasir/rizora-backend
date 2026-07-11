package com.rizora.core.modules.session.controller;

import com.rizora.core.modules.session.dto.request.SessionTokenRequest;
import com.rizora.core.modules.session.service.SessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/session")
@RequiredArgsConstructor
public class SessionController {

    private final SessionService sessionService;

    @PostMapping("/token")
    public ResponseEntity<?> generateToken(
            @Valid @RequestBody SessionTokenRequest request
    ) {

        return sessionService.generateToken(request);

    }

}