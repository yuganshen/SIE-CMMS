package com.agroalert.sie.tarea;

import com.agroalert.sie.servicio.PlanPreventivoService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class PreventivoScheduler {
    private final PlanPreventivoService planPreventivoService;

    public PreventivoScheduler(PlanPreventivoService planPreventivoService) {
        this.planPreventivoService = planPreventivoService;
    }

    @Scheduled(cron = "0 0 6 * * *", zone = "America/Lima")
    public void revisarPreventivos() {
        planPreventivoService.revisarTodosLosPlanes();
    }
}
