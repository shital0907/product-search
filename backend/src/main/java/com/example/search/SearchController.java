package com.example.search;

import static org.springframework.data.mongodb.core.query.Criteria.where;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class SearchController {
    private static final Set<String> CATEGORIES = Set.of("TOOLS", "OFFICE", "ELECTRONICS");
    /** Highest code point: upper bound for a prefix range. */
    private static final String MAX_CHAR = new String(Character.toChars(0x10FFFF));

    public record Item(String id, String name, String category, long priceCents) {
    }

    public record Page(List<Item> items, int page, int size, long total, long totalPages) {
    }

    private final MongoTemplate mongo;

    public SearchController(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @GetMapping("/api/products/search")
    public Page search(@RequestParam(defaultValue = "") String q,
                       @RequestParam(defaultValue = "") String category,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "20") int size) {
        String prefix = q.strip().toLowerCase(Locale.ROOT);
        String cat = category.strip();
        require(prefix.length() <= 80, "q must be at most 80 characters");
        require(cat.isEmpty() || CATEGORIES.contains(cat), "unknown category");
        require(page >= 0 && page <= 1000, "page must be 0-1000");
        require(size >= 1 && size <= 100, "size must be 1-100");

        Query query = new Query(where("active").is(true));
        if (!cat.isEmpty()) {
            query.addCriteria(where("category").is(cat));
        }
        if (!prefix.isEmpty()) {
            // A range instead of a regex: user input stays literal and the index is used.
            query.addCriteria(where("nameKey").gte(prefix).lt(prefix + MAX_CHAR));
        }
        long total = mongo.count(query, Product.class);

        query.with(Sort.by("nameKey", "_id")).skip((long) page * size).limit(size);
        List<Item> items = mongo.find(query, Product.class).stream()
                .map(p -> new Item(p.id(), p.name(), p.category(), p.priceCents()))
                .toList();
        return new Page(items, page, size, total, (total + size - 1) / size);
    }

    private static void require(boolean ok, String message) {
        if (!ok) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
    }
}
