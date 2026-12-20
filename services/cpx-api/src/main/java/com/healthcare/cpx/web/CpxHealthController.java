package com.healthcare.cpx.web;

import com.healthcare.cpx.config.CpxProperties;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/clinical-patient-experience/v1")
public class CpxHealthController {

    private final CpxProperties props;

    public CpxHealthController(CpxProperties props) {
        this.props = props;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "ok", true,
                "product", "clinical-patient-experience",
                "specId", props.specId(),
                "apiVersion", 1,
                "features", List.of("check-in-session", "readiness", "staff-queue"));
    }
}