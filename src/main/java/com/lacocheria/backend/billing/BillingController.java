package com.lacocheria.backend.billing;

import com.lacocheria.backend.billing.BillingDtos.CreateInstallmentRequest;
import com.lacocheria.backend.billing.BillingDtos.InstallmentView;
import com.lacocheria.backend.billing.BillingDtos.PaymentRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/installments")
public class BillingController {
    private final BillingService service;

    public BillingController(BillingService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<InstallmentView> create(@Valid @RequestBody CreateInstallmentRequest request) {
        InstallmentView created = service.create(request);
        return ResponseEntity.created(URI.create("/api/installments/" + created.id())).body(created);
    }

    @GetMapping
    public List<InstallmentView> listForFamily(@RequestParam Long familyId) {
        return service.listForFamily(familyId);
    }

    @GetMapping("/{id}")
    public InstallmentView get(@PathVariable Long id) { return service.get(id); }

    @PostMapping("/{id}/payments")
    public ResponseEntity<InstallmentView> pay(@PathVariable Long id,
                                                @Valid @RequestBody PaymentRequest request) {
        return ResponseEntity.ok(service.pay(id, request));
    }
}
