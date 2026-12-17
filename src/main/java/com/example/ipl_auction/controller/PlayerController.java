package com.example.ipl_auction.controller;

import com.example.ipl_auction.entity.Player;
import com.example.ipl_auction.repository.PlayerRepository;
import com.example.ipl_auction.service.NewsService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@Controller
public class PlayerController {

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private NewsService newsService;

    private static final double TOTAL_PURSE = 130.0;
    private static final String OWNER_COOKIE = "IPL_USER_ID";
    private static final List<String> DEFAULT_TEAMS = List.of("CSK", "DC", "GT", "KKR", "LSG", "MI", "PBKS", "RR", "RCB", "SRH");

    private static final Map<String, String> TEAM_FULL_NAMES = Map.of(
        "CSK", "Chennai Super Kings", "DC", "Delhi Capitals",
        "GT", "Gujarat Titans", "KKR", "Kolkata Knight Riders",
        "LSG", "Lucknow Super Giants", "MI", "Mumbai Indians",
        "PBKS", "Punjab Kings", "RR", "Rajasthan Royals",
        "RCB", "Royal Challengers Bengaluru", "SRH", "Sunrisers Hyderabad"
    );

    private static final Map<String, String> TEAM_COLORS = Map.of(
        "CSK", "linear-gradient(135deg, #d4a017, #7a5c00)",
        "DC",  "linear-gradient(135deg, #17479e, #0b2454)",
        "GT",  "linear-gradient(135deg, #1b2133, #0b0e17)",
        "KKR", "linear-gradient(135deg, #3a225d, #1f1135)",
        "LSG", "linear-gradient(135deg, #0057e2, #00296b)",
        "MI",  "linear-gradient(135deg, #004ba0, #00234d)",
        "PBKS","linear-gradient(135deg, #b30000, #5c0000)",
        "RR",  "linear-gradient(135deg, #ea1a85, #7d0a46)",
        "RCB", "linear-gradient(135deg, #b91c1c, #18181b)",
        "SRH", "linear-gradient(135deg, #e65100, #7a2900)"
    );

    // Har visitor ko ek unique cookie ID deta hai (30 days valid)
    private String getOrCreateOwnerId(HttpServletRequest request, HttpServletResponse response) {
        if (request.getCookies() != null) {
            for (Cookie c : request.getCookies()) {
                if (OWNER_COOKIE.equals(c.getName()) && c.getValue() != null && !c.getValue().isBlank()) {
                    return c.getValue();
                }
            }
        }
        String newId = UUID.randomUUID().toString();
        Cookie cookie = new Cookie(OWNER_COOKIE, newId);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(60 * 60 * 24 * 30); // 30 days
        response.addCookie(cookie);
        return newId;
    }

    @GetMapping("/overview")
    public String viewOverviewPage(HttpServletRequest request, HttpServletResponse response, Model model) {
        String ownerId = getOrCreateOwnerId(request, response);

        Set<String> allTeams = new TreeSet<>(DEFAULT_TEAMS);
        allTeams.addAll(playerRepository.findAllDistinctTeamsByOwner(ownerId));

        List<Map<String, Object>> teamCards = new ArrayList<>();
        int totalPlayers = 0;
        double totalSpentAll = 0.0;

        for (String team : allTeams) {
            List<Player> squad = playerRepository.findByOwnerIdAndTeamOrderByPriceDesc(ownerId, team);
            double spent = squad.stream().mapToDouble(Player::getPrice).sum();
            double remaining = TOTAL_PURSE - spent;
            long overseas = squad.stream().filter(Player::isOverseas).count();

            totalPlayers += squad.size();
            totalSpentAll += spent;

            Map<String, Object> card = new HashMap<>();
            card.put("code", team);
            card.put("name", TEAM_FULL_NAMES.getOrDefault(team, team));
            card.put("bg", TEAM_COLORS.getOrDefault(team, "linear-gradient(135deg, #1d4ed8, #0f172a)"));
            card.put("count", squad.size());
            card.put("overseas", overseas);
            card.put("spent", String.format("%.2f", spent));
            card.put("remaining", String.format("%.2f", remaining));
            teamCards.add(card);
        }

        double totalLeaguePurse = allTeams.size() * TOTAL_PURSE;
        double totalRemainingAll = totalLeaguePurse - totalSpentAll;

        model.addAttribute("teamCards", teamCards);
        model.addAttribute("totalTeams", allTeams.size());
        model.addAttribute("totalPlayers", totalPlayers);
        model.addAttribute("totalSpentAll", String.format("%.2f", totalSpentAll));
        model.addAttribute("totalRemainingAll", String.format("%.2f", totalRemainingAll));
        model.addAttribute("liveNews", newsService.fetchLiveSportsNews(9));
        return "overview";
    }

    @GetMapping("/api/news")
    @ResponseBody
    public List<Map<String, String>> getLiveNewsApi() {
        return newsService.fetchLiveSportsNews(9);
    }

    @GetMapping("/")
    public String viewHomePage(
            HttpServletRequest request,
            HttpServletResponse response,
            @RequestParam(value = "team", defaultValue = "") String selectedTeam,
            @RequestParam(value = "view", defaultValue = "") String view,
            @RequestParam(value = "q", defaultValue = "") String searchQuery,
            @RequestParam(value = "role", defaultValue = "ALL") String roleFilter,
            @RequestParam(value = "sort", defaultValue = "desc") String sort,
            Model model) {

        String ownerId = getOrCreateOwnerId(request, response);

        if (selectedTeam.isBlank() && view.isBlank()) {
            return "redirect:/overview";
        }
        if (view.isBlank()) view = "teams";
        if (selectedTeam.isBlank()) selectedTeam = "RR";

        selectedTeam = selectedTeam.toUpperCase();
        Set<String> allTeams = new TreeSet<>(DEFAULT_TEAMS);
        allTeams.addAll(playerRepository.findAllDistinctTeamsByOwner(ownerId));

        List<Player> players;
        if ("sold".equalsIgnoreCase(view)) {
            players = playerRepository.findByOwnerIdAndStatusNotIgnoreCaseOrderByPriceDesc(ownerId, "Unsold");
        } else if ("unsold".equalsIgnoreCase(view)) {
            players = playerRepository.findByOwnerIdAndStatusIgnoreCaseOrderByPriceDesc(ownerId, "Unsold");
        } else {
            players = "asc".equalsIgnoreCase(sort)
                    ? playerRepository.findByOwnerIdAndTeamOrderByPriceAsc(ownerId, selectedTeam)
                    : playerRepository.findByOwnerIdAndTeamOrderByPriceDesc(ownerId, selectedTeam);
        }

        double spent = players.stream().mapToDouble(Player::getPrice).sum();
        double remaining = TOTAL_PURSE - spent;
        long overseasCount = players.stream().filter(Player::isOverseas).count();
        long boughtCount = players.stream().filter(p -> "New".equalsIgnoreCase(p.getStatus())).count();
        int totalCount = players.size();

        if (!searchQuery.isBlank()) {
            String qLower = searchQuery.toLowerCase();
            players = players.stream()
                    .filter(p -> p.getName() != null && p.getName().toLowerCase().contains(qLower))
                    .collect(Collectors.toList());
        }
        if (!"ALL".equalsIgnoreCase(roleFilter)) {
            players = players.stream()
                    .filter(p -> roleFilter.equalsIgnoreCase(p.getRole()))
                    .collect(Collectors.toList());
        }

        model.addAttribute("players", players);
        model.addAttribute("view", view);
        model.addAttribute("selectedTeam", selectedTeam);
        model.addAttribute("teamFullName", TEAM_FULL_NAMES.getOrDefault(selectedTeam, selectedTeam));
        model.addAttribute("teamBannerBg", TEAM_COLORS.getOrDefault(selectedTeam, "linear-gradient(135deg, #1d4ed8, #0f172a)"));
        model.addAttribute("allTeams", allTeams);
        model.addAttribute("spent", String.format("%.2f", spent));
        model.addAttribute("remaining", String.format("%.2f", remaining));
        model.addAttribute("overseasCount", overseasCount);
        model.addAttribute("boughtCount", boughtCount);
        model.addAttribute("totalCount", totalCount);
        model.addAttribute("searchQuery", searchQuery);
        model.addAttribute("roleFilter", roleFilter);
        model.addAttribute("sort", sort);
        model.addAttribute("purseExceeded", remaining < 0);
        model.addAttribute("overseasExceeded", overseasCount > 8);
        return "index";
    }

    @GetMapping("/player/{id}")
    public String viewPlayerDetail(@PathVariable("id") Long id, HttpServletRequest request, HttpServletResponse response, Model model) {
        String ownerId = getOrCreateOwnerId(request, response);
        Player player = playerRepository.findById(id)
                .filter(p -> ownerId.equals(p.getOwnerId()))
                .orElseThrow(() -> new IllegalArgumentException("Player not found or access denied"));
        model.addAttribute("player", player);
        model.addAttribute("teamFullName", TEAM_FULL_NAMES.getOrDefault(player.getTeam(), player.getTeam()));
        model.addAttribute("teamBannerBg", TEAM_COLORS.getOrDefault(player.getTeam(), "linear-gradient(135deg, #1d4ed8, #0f172a)"));
        return "player-detail";
    }

    @GetMapping("/add")
    public String showAddForm(@RequestParam(value = "team", defaultValue = "RR") String team, Model model) {
        Player player = new Player();
        player.setTeam(team.toUpperCase());
        player.setStatus("New");
        player.setCapped(true);
        model.addAttribute("player", player);
        return "player-form";
    }

    @PostMapping("/save")
    public String savePlayer(@ModelAttribute("player") Player player, HttpServletRequest request, HttpServletResponse response) {
        String ownerId = getOrCreateOwnerId(request, response);
        player.setOwnerId(ownerId);

        if ("Unsold".equalsIgnoreCase(player.getStatus())) {
            player.setTeam("UNSOLD");
            player.setPrice(0.0);
        } else {
            player.setTeam(player.getTeam().trim().toUpperCase());
        }
        playerRepository.save(player);
        return "Unsold".equalsIgnoreCase(player.getStatus())
                ? "redirect:/?view=unsold"
                : "redirect:/?team=" + player.getTeam();
    }

    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable("id") Long id, HttpServletRequest request, HttpServletResponse response, Model model) {
        String ownerId = getOrCreateOwnerId(request, response);
        Player player = playerRepository.findById(id)
                .filter(p -> ownerId.equals(p.getOwnerId()))
                .orElseThrow(() -> new IllegalArgumentException("Player not found or access denied"));
        model.addAttribute("player", player);
        return "player-form";
    }

    @GetMapping("/delete/{id}")
    public String deletePlayer(@PathVariable("id") Long id, HttpServletRequest request, HttpServletResponse response) {
        String ownerId = getOrCreateOwnerId(request, response);
        Player player = playerRepository.findById(id)
                .filter(p -> ownerId.equals(p.getOwnerId()))
                .orElseThrow(() -> new IllegalArgumentException("Player not found or access denied"));
        String team = player.getTeam();
        String status = player.getStatus();
        playerRepository.deleteById(id);
        return "Unsold".equalsIgnoreCase(status)
                ? "redirect:/?view=unsold"
                : "redirect:/?team=" + team;
    }
}
