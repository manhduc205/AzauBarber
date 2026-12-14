package com.manhduc205.azaubarber.controllers;

import com.manhduc205.azaubarber.models.dtos.request.BanRequest;
import com.manhduc205.azaubarber.models.dtos.response.*;
import com.manhduc205.azaubarber.services.AuditService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AuditController {
    private final AuditService audit;

    @GetMapping("/audit")
    public AuditResponse search(@RequestParam(defaultValue = "") String phone,
                                @RequestParam(defaultValue = "false") boolean warnings,
                                @RequestParam(defaultValue = "0") int page) {
        return audit.search(phone, warnings, page);
    }

    @GetMapping("/bans")
    public List<BanResponse> bans() {
        return audit.bans();
    }

    @PostMapping("/bans")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void ban(@Valid @RequestBody BanRequest body) {
        audit.ban(body);
    }

    @DeleteMapping("/bans/{phone}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unban(@PathVariable String phone) {
        audit.unban(phone);
    }
}
