package com.mdshahriar.outfit;

import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
class PreferencesController {

    private final PreferencesRepository preferences;

    PreferencesController(PreferencesRepository preferences) {
        this.preferences = preferences;
    }

    @GetMapping("/api/preferences")
    Preferences load() {
        return preferences.load();
    }

    @PutMapping("/api/preferences")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void save(@RequestBody Preferences changed) {
        preferences.replace(changed);
    }

    @GetMapping("/api/starter-colours")
    Set<String> starter(@RequestParam StarterColours.Tone tone, @RequestParam StarterColours.Undertone undertone) {
        return StarterColours.suggest(tone, undertone);
    }
}
