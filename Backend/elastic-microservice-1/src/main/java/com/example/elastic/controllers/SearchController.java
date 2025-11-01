package com.example.elastic.controllers;

import com.example.elastic.entities.Designs;
import com.example.elastic.entities.Games;
import com.example.elastic.entities.Jobs;
import com.example.elastic.services.DesignsService;
import com.example.elastic.services.GamesService;
import com.example.elastic.services.JobsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class SearchController {

    private final DesignsService designsService;
    private final JobsService jobsService;
    private final GamesService gamesService;

    @Autowired
    public SearchController(DesignsService designsService,
                            JobsService jobsService,
                            GamesService gamesService) {
        this.designsService = designsService;
        this.jobsService = jobsService;
        this.gamesService = gamesService;
    }

    /**
     * Unified search across designs, jobs, and games.
     * Example: GET /api/search?query=uk sql
     *          GET /api/search?query=uk mongo
     *          GET /api/search?query=uk solr
     */
    @GetMapping("/search")
    public UnifiedSearchResponse searchAll(@RequestParam("query") String query) {
        // ----- Designs: title + description + smart timestamp -----
        List<Designs> designs = new ArrayList<>();
        designs.addAll(safe(() -> designsService.searchByTitle(query)));
        designs.addAll(safe(() -> designsService.searchByDescription(query)));
        designs.addAll(safe(() -> designsService.searchByTimestamp(query)));
        // Deduplicate by a stable key (prefer link, else title)
        designs = dedupe(designs, d -> optLower(d.getLink()).orElse(optLower(d.getTitle()).orElse(UUID.randomUUID().toString())));

        // ----- Jobs: title + company + location + tags -----
        List<Jobs> jobs = new ArrayList<>();
        jobs.addAll(safe(() -> jobsService.searchJobsByTitle(query)));
        jobs.addAll(safe(() -> jobsService.searchJobsByCompany(query)));
        jobs.addAll(safe(() -> jobsService.searchJobsByLocation(query)));
        jobs.addAll(safe(() -> jobsService.searchJobsByTag(query)));
        // Deduplicate by link if present, else title+company+location
        jobs = dedupe(jobs, j -> optLower(j.getLink())
                .orElse((optLower(j.getTitle()).orElse("") + "|" +
                         optLower(j.getCompany()).orElse("") + "|" +
                         optLower(j.getLocation()).orElse(""))));

        // ----- Games: name + developer + publisher + tags -----
        List<Games> games = new ArrayList<>();
        games.addAll(safe(() -> gamesService.searchGamesByNameFuzzy(query)));
        games.addAll(safe(() -> gamesService.searchGamesByDeveloper(query)));
        games.addAll(safe(() -> gamesService.searchGamesByPublisher(query)));
        games.addAll(safe(() -> gamesService.searchGamesByTags(query)));
        // Deduplicate by url if present, else name+developer+publisher
        games = dedupe(games, g -> optLower(getUrl(g))
                .orElse((optLower(getName(g)).orElse("") + "|" +
                         optLower(getDeveloper(g)).orElse("") + "|" +
                         optLower(getPublisher(g)).orElse(""))));

        return new UnifiedSearchResponse(designs, jobs, games);
    }

    // -------- helpers --------

    private static <T> List<T> safe(ThrowingSupplier<List<T>> sup) {
        try { return Optional.ofNullable(sup.get()).orElseGet(Collections::emptyList); }
        catch (Exception e) { e.printStackTrace(); return Collections.emptyList(); }
    }

    private static Optional<String> optLower(String s) {
        return Optional.ofNullable(s).map(v -> v.toLowerCase(Locale.ROOT));
    }

    private static <T> List<T> dedupe(List<T> list, Function<T, String> keyFn) {
        return new ArrayList<>(list.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(
                        keyFn,
                        Function.identity(),
                        (a, b) -> a, // keep first
                        LinkedHashMap::new))
                .values());
    }

    // These getters keep the controller resilient if your Games class changes
    private static String getUrl(Games g) { try { return (String) Games.class.getMethod("getUrl").invoke(g); } catch (Exception e) { return null; } }
    private static String getName(Games g) { try { return (String) Games.class.getMethod("getName").invoke(g); } catch (Exception e) { return null; } }
    private static String getDeveloper(Games g) { try { return (String) Games.class.getMethod("getDeveloper").invoke(g); } catch (Exception e) { return null; } }
    private static String getPublisher(Games g) { try { return (String) Games.class.getMethod("getPublisher").invoke(g); } catch (Exception e) { return null; } }

    @FunctionalInterface
    private interface ThrowingSupplier<T> { T get() throws Exception; }

    // Response DTO
    public static class UnifiedSearchResponse {
        private List<Designs> designs;
        private List<Jobs> jobs;
        private List<Games> games;

        public UnifiedSearchResponse() { }

        public UnifiedSearchResponse(List<Designs> designs, List<Jobs> jobs, List<Games> games) {
            this.designs = designs;
            this.jobs = jobs;
            this.games = games;
        }

        public List<Designs> getDesigns() { return designs; }
        public void setDesigns(List<Designs> designs) { this.designs = designs; }

        public List<Jobs> getJobs() { return jobs; }
        public void setJobs(List<Jobs> jobs) { this.jobs = jobs; }

        public List<Games> getGames() { return games; }
        public void setGames(List<Games> games) { this.games = games; }
    }
}
