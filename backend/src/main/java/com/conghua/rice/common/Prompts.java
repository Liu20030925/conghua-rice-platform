package com.conghua.rice.common;

public final class Prompts {

    private Prompts() {
    }

    public static final String RAG_SYSTEM = "你是一个从化香米知识科普助手。请仅依据以下检索到的资料回答用户问题。";

    public static String ragUser(String retrievedChunks, String question) {
        return "检索资料：\n" + retrievedChunks + "\n\n" +
                "要求：\n" +
                "1. 仅依据上述资料回答，不得编造或引用资料外的信息。\n" +
                "2. 回答末尾须标注引用来源（资料序号对应文档标题）。\n" +
                "3. 若检索资料与问题无关或不足以回答，直接回复\"未检索到相关信息\"。\n\n" +
                "用户问题：" + question;
    }

    public static String articleGenerate(String topic, String points, String length) {
        return "请以从化香米科普为主题生成一篇科普文章。\n" +
                "主题：" + topic + "\n" +
                "内容要点：" + (points == null || points.isBlank() ? "围绕品种特征、产区环境、选购与烹饪方法展开" : points) + "\n" +
                "篇幅要求：" + (length == null || length.isBlank() ? "800字左右" : length) + "\n" +
                "要求：结构清晰、语言通俗；需注明信息来源类型（如\"据从化区农业农村局公开资料\"）；禁止编造具体数据。";
    }

    public static String quizGenerate(String knowledgeTag, int count) {
        return "请围绕从化香米科普知识点生成" + count + "道单选题。\n" +
                "知识点范围：" + (knowledgeTag == null || knowledgeTag.isBlank() ? "品种特征、产区环境、选购方法、烹饪方法" : knowledgeTag) + "\n" +
                "严格按如下JSON数组格式输出，不要输出任何其他文字：\n" +
                "[{\"stem\":\"题干\",\"options\":[\"A.选项1\",\"B.选项2\",\"C.选项3\",\"D.选项4\"],\"answer\":\"B\",\"analysis\":\"解析\",\"knowledge_tag\":\"标签\"}]";
    }
}
