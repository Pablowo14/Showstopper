package com.showstopper.api.web.controller;

import com.showstopper.api.core.security.discord.DiscordOAuthService;
import com.showstopper.api.core.security.discord.DiscordOAuthService.DiscordAuthUrl;
import com.showstopper.api.domain.model.User;
import com.showstopper.api.domain.service.UserService;
import com.showstopper.api.web.dto.user.SetPasswordRequestDto;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/users")
@CrossOrigin(origins = "*", allowedHeaders = "*")
public class UserController {

    private final UserService userService;
    private final DiscordOAuthService discordOAuthService;

    public UserController(UserService userService, DiscordOAuthService discordOAuthService) {
        this.userService = userService;
        this.discordOAuthService = discordOAuthService;
    }

    @GetMapping("/me/recent-matches")
    public ResponseEntity<?> getRecentMatches(
            @RequestParam(defaultValue = "0") int offset,
            @RequestParam(defaultValue = "5") int count) {
        User user = userService.requireAuthenticatedUser();
        return ResponseEntity.ok(userService.getRecentMatches(user, offset, count));
    }

    @GetMapping("/me/upcoming-matches")
    public ResponseEntity<?> getUpcomingMatches() {
        User user = userService.requireAuthenticatedUser();
        return ResponseEntity.ok(userService.getUpcomingMatches(user));
    }

    @PostMapping("/sync-riot")
    public void syncRiotProfile(@RequestParam String gameName, @RequestParam String tagLine) {
        userService.rejectLegacySyncRiotEndpoint();
    }

    @PostMapping("/me/riot/link/start")
    public ResponseEntity<?> startRiotLink(@RequestParam String gameName, @RequestParam String tagLine) {
        User user = userService.requireAuthenticatedUser();
        return ResponseEntity.ok(userService.startRiotLink(user, gameName, tagLine));
    }

    @PostMapping("/me/riot/link/confirm")
    public ResponseEntity<?> confirmRiotLink() {
        User user = userService.requireAuthenticatedUser();
        return ResponseEntity.ok(userService.confirmRiotLink(user));
    }

    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser() {
        User user = userService.requireAuthenticatedUser();
        return ResponseEntity.ok(userService.buildCurrentUserProfile(user));
    }

    @PostMapping("/me/password")
    public ResponseEntity<Map<String, String>> setPassword(@Valid @RequestBody SetPasswordRequestDto body) {
        User user = userService.requireAuthenticatedUser();
        return ResponseEntity.ok(userService.setPassword(user, body));
    }

    @GetMapping("/me/discord/url")
    public ResponseEntity<Map<String, String>> getDiscordLinkUrl(
            @RequestParam(defaultValue = "web") String platform,
            @RequestParam(required = false) String redirectUri
    ) {
        User user = userService.requireAuthenticatedUser();
        DiscordAuthUrl authUrl = discordOAuthService.buildLinkAuthorizationUrl(platform, user.getId(), redirectUri);
        Map<String, String> body = new HashMap<>();
        body.put("url", authUrl.url());
        body.put("state", authUrl.state());
        return ResponseEntity.ok(body);
    }

    @PostMapping("/me/discord/link")
    public ResponseEntity<Map<String, String>> linkDiscordToMe(
            @RequestParam String code,
            @RequestParam("state") String oauthState) {
        User user = userService.requireAuthenticatedUser();
        discordOAuthService.linkDiscordToExistingUser(user, code, oauthState);
        Map<String, String> body = new HashMap<>();
        body.put("message", "Discord vinculado correctamente.");
        return ResponseEntity.ok(body);
    }
}
