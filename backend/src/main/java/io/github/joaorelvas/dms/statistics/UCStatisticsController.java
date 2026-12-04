package io.github.joaorelvas.dms.statistics;

import org.springframework.web.bind.annotation.*;

import io.github.joaorelvas.dms.security.AccessGuard;
import io.github.joaorelvas.dms.statistics.dto.UCStatisticsDto;
import io.github.joaorelvas.dms.statistics.service.UCStatisticsService;

@RestController
@RequestMapping("/ucs/{ucId}/statistics")
public class UCStatisticsController {
    private final UCStatisticsService statisticsService;
    private final AccessGuard access;

    public UCStatisticsController(UCStatisticsService statisticsService, AccessGuard access) {
        this.statisticsService = statisticsService;
        this.access = access;
    }

    @GetMapping
    public UCStatisticsDto getUCStatistics(@PathVariable Long ucId) {
        access.requireStaffOrAdmin(ucId);
        return statisticsService.getUCStatistics(ucId);
    }
}
