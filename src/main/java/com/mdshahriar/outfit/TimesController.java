package com.mdshahriar.outfit;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/times")
class TimesController {

    private final OutingRepository outings;

    TimesController(OutingRepository outings) {
        this.outings = outings;
    }

    @GetMapping
    List<Outing> load(@AuthenticationPrincipal Account me) {
        return outings.load(me.id());
    }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void save(@AuthenticationPrincipal Account me, @RequestBody List<Outing> times) {
        if (times.isEmpty()) {
            throw new BadRequestException("Choose at least one time of day.");
        }
        if (times.stream().anyMatch(time -> time.from() < 0 || time.from() >= time.to() || time.to() > 23)) {
            throw new BadRequestException("Each time needs to end after it starts.");
        }
        if (times.stream().map(Outing::part).distinct().count() < times.size()) {
            throw new BadRequestException("Each time of day can only be used once.");
        }
        outings.replace(me.id(), times);
    }
}
