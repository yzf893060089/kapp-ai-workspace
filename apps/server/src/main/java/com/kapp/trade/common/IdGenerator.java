package com.kapp.trade.common;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

public final class IdGenerator {

    private static final DateTimeFormatter COMPACT_TS = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private IdGenerator() {
    }

    public static String nextId(String prefix) {
        String ts = LocalDateTime.now().format(COMPACT_TS);
        int rand = ThreadLocalRandom.current().nextInt(1000, 9999);
        return prefix + ts + rand;
    }
}
