package com.conghua.rice.common;

public final class RedisKeys {

    private RedisKeys() {
    }

    public static final String JWT_BLACKLIST = "jwt:blacklist:";
    public static final String ARTICLE = "cache:article:";
    public static final String ARTICLE_HOT = "cache:article:hot:top";
    public static final String BASE_LIST = "cache:base:list";
    public static final String RANK_POINTS = "rank:points";
    public static final String QA_CACHE = "qa:cache:";
    public static final String VISIT_COUNT = "visit:count:";
    public static final String RATE_API = "rate:api:";
    public static final String SAFETY_KEYWORDS = "safety:keywords";
    public static final String KB_VERSION = "kb:version";
    /** 向量库删除失败的切片 ID 补偿队列（Redis Set，定时任务重试） */
    public static final String KB_VECTOR_RETRY = "kb:vector:retry";
    public static final String USER_DISABLED = "user:disabled:";
    public static final String LEARNING_ADVICE = "learning:advice:";
    public static final String RICE_CALENDAR = "rice:calendar:";
    public static final String SMART_MISTAKE = "smart:mistake:";
    public static final String SMART_ADAPTIVE = "smart:adaptive:";
    public static final String SMART_WEEKLY = "smart:weekly:";
    public static final String SMART_HIGHLIGHT = "smart:highlight:";
    public static final String SMART_FOLLOWUP = "smart:followup:";
    public static final String SMART_FLASHCARD = "smart:flashcard:";

    public static String qaCacheKey(String questionHash, String kbVersion) {
        return QA_CACHE + questionHash + ":" + kbVersion;
    }
}
