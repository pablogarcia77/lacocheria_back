package com.lacocheria.backend.plan;

import com.lacocheria.backend.plan.PlanDtos.CreateRequest;
import com.lacocheria.backend.plan.PlanDtos.DetailsRequest;
import com.lacocheria.backend.plan.PlanDtos.PlanView;
import com.lacocheria.backend.plan.PlanDtos.TariffRequest;
import com.lacocheria.backend.plan.PlanDtos.TariffView;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/plans")
public class PlanController {
    private final PlanService service;

    public PlanController(PlanService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<PlanView> create(@Valid @RequestBody CreateRequest request) {
        PlanView created = service.create(request);
        return ResponseEntity.created(URI.create("/api/plans/" + created.id())).body(created);
    }

    @GetMapping
    public List<PlanView> list(@RequestParam(required = false) Boolean active) {
        return service.list(active == null || active);
    }

    @GetMapping("/{id}")
    public PlanView get(@PathVariable Long id) { return service.get(id); }

    @PutMapping("/{id}")
    public PlanView update(@PathVariable Long id, @Valid @RequestBody DetailsRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> archive(@PathVariable Long id) {
        service.archive(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/tariffs")
    public ResponseEntity<TariffView> addTariff(@PathVariable Long id,
                                                 @Valid @RequestBody TariffRequest request) {
        TariffView created = service.addTariff(id, request);
        return ResponseEntity.created(URI.create("/api/plans/" + id + "/tariffs/" + created.id()))
                .body(created);
    }

    @GetMapping("/{id}/tariffs")
    public List<TariffView> history(@PathVariable Long id) { return service.history(id); }
}
