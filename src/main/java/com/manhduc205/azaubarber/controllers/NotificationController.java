package com.manhduc205.azaubarber.controllers;

import com.manhduc205.azaubarber.configs.FirebaseConfig;
import com.manhduc205.azaubarber.models.dtos.request.DeviceRequest;
import com.manhduc205.azaubarber.models.dtos.response.*;
import com.manhduc205.azaubarber.services.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService service;
    private final FirebaseConfig.Web web;
    @Value("${firebase.enabled:false}")
    private boolean enabled;

    @GetMapping("/push-config")
    public ResponseEntity<FirebaseConfig.Web> config() {
        return enabled ? ResponseEntity.ok(web) : ResponseEntity.noContent().build();
    }

    @PutMapping("/devices")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void register(Principal user, @RequestBody @Valid DeviceRequest device) {
        service.register(user.getName(), device);
    }

    @DeleteMapping("/devices/{deviceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unregister(Principal user, @PathVariable UUID deviceId) {
        service.unregister(user.getName(), deviceId);
    }

    @GetMapping("/notifications")
    public InboxResponse inbox(Principal user, @RequestParam(required = false) Long before) {
        return service.inbox(user.getName(), before == null ? Long.MAX_VALUE : before);
    }

    @GetMapping("/notifications/{id}/booking")
    public BookingResponse detail(Principal user, @PathVariable long id) {
        return service.booking(user.getName(), id);
    }

    @PatchMapping("/notifications/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void read(Principal user, @PathVariable long id) {
        service.markRead(user.getName(), id);
    }

    @PatchMapping("/notifications/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void readAll(Principal user) {
        service.markRead(user.getName(), null);
    }
}
