package com.example.search;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.boot.CommandLineRunner;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.stereotype.Component;

/** Creates indexes and, on an empty database, 50,007 deterministic products. */
@Component
public class DataSeeder implements CommandLineRunner {
    private final MongoTemplate mongo;

    public DataSeeder(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public void run(String... args) {
        var indexes = mongo.indexOps(Product.class);
        indexes.ensureIndex(new Index().on("active", Direction.ASC)
                .on("nameKey", Direction.ASC).on("_id", Direction.ASC));
        indexes.ensureIndex(new Index().on("active", Direction.ASC).on("category", Direction.ASC)
                .on("nameKey", Direction.ASC).on("_id", Direction.ASC));
        if (mongo.estimatedCount(Product.class) > 0) {
            return;
        }
        List<Product> batch = new ArrayList<>(List.of(
                product("FIX-001", "Alpha Drill", "TOOLS", 10000, true),
                product("FIX-002", "Alpha Drill", "TOOLS", 12000, true),
                product("FIX-003", "Alpha Driver", "TOOLS", 9000, true),
                product("FIX-004", "Alpha Hidden", "TOOLS", 8000, false),
                product("FIX-005", "A+B Adapter", "ELECTRONICS", 1500, true),
                product("FIX-006", "AB Adapter", "ELECTRONICS", 1400, true),
                product("FIX-007", "Alpha Notebook", "OFFICE", 500, true)));
        String[] categories = {"TOOLS", "OFFICE", "ELECTRONICS"};
        for (int i = 1; i <= 50_000; i++) {
            batch.add(product("ITEM-%05d".formatted(i), "Item %05d".formatted(i),
                    categories[i % 3], 100 + i % 9900, true));
            if (batch.size() >= 1000) {
                mongo.insertAll(batch);
                batch.clear();
            }
        }
        mongo.insertAll(batch);
    }

    private static Product product(String id, String name, String category, long cents, boolean active) {
        return new Product(id, name, name.toLowerCase(Locale.ROOT), category, cents, active);
    }
}
