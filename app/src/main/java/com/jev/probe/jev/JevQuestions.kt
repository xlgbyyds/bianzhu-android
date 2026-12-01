package com.jev.probe.jev

import com.jev.probe.core.ChatSnapshot
import com.jev.probe.core.kb.LogEntry
import org.json.JSONArray
import org.json.JSONObject

/**
 * Fixed Jev question set, ported verbatim from tools/jev/questions.py (the
 * wording that passed calibration). Instructions/criteria in English; chat text
 * stays Chinese. The state `from` field uses "me"/"other" (the instructions
 * already refer to "the other person" throughout).
 */
object JevQuestions {

    /**
     * Appended to every question so the D-stage `background` field (relationship,
     * contact notes, knowledge-base hits) reads as given context rather than as
     * an off-topic digression that should be penalized.
     */
    const val BACKGROUND_NOTE =
        " Facts given in background are provided context, not off-topic." +
        " The visible chat is only a viewport, with no reliable delivery timestamps;" +
        " do not assume an old visible message was just sent."

    private fun noul(instructions: String, t: String, f: String) = JSONObject().apply {
        put("type", "noul")
        put("instructions", instructions + BACKGROUND_NOTE)
        put("criteria", JSONObject().put("true", t).put("false", f))
    }

    private fun choice(instructions: String, criteria: Map<String, String>) = JSONObject().apply {
        put("type", "choice")
        put("instructions", instructions + BACKGROUND_NOTE)
        put("criteria", JSONObject().also { c -> criteria.forEach { (k, v) -> c.put(k, v) } })
    }

    private fun score(instructions: String, levels: List<String>) = JSONObject().apply {
        put("type", "score")
        put("instructions", instructions + BACKGROUND_NOTE)
        put("criteria", JSONArray().also { a -> levels.forEach { a.put(it) } })
    }

    /** The 7 judgment questions. Returns a fresh JSONObject each call. */
    fun judge(): JSONObject = JSONObject().apply {
        put("invitation_opportunity", choice(
            "Should the UI offer an optional invitation-planning button? This is a hint, not agreement or a probability of attraction. " +
                "Use the actual other-person words and shared context. Offer for an actionable shared activity or new feasible time, " +
                "or confirm if the other person actually accepted. A first low-pressure invitation need not wait for romantic certainty. " +
                "After an unanswered invitation, require new information or a changed practical condition. " +
                "A lone laugh, emoji, quick reply, old availability or user's own wish is insufficient. " +
                "Do not offer during explicit rejection, an unanswered repeated request, unresolved distress or uncertain speaker identity. " +
                "The original visible timestamp can be old; unknown send time stays unknown.",
            linkedMapOf("offer" to "There is a grounded opening to consider a concrete invitation.",
                "confirm" to "The other person agreed or supplied an alternative; logistics remain.",
                "none" to "No grounded opportunity now, uncertain evidence, or current context calls for another action.")))
        put("literal_question", noul(
            "Is the other person's latest message meant purely literally, with no subtext? " +
                "Judge from the whole thread, not one sentence in isolation.",
            "The latest message is a straightforward statement, question, or plan " +
                "with no implied accusation, test, sarcasm, hint, or unsaid request.",
            "There is subtext: a test of whether you remember or care, sarcasm, " +
                "an implied complaint, a hint they will not say outright, a trap question, " +
                "an accusation dressed as a question, or a cold/short line that really means blame."
        ))
        put("true_intent", choice(
            "What is the other person's true intent in the latest message, given the full conversation? " +
                "Prefer tone and context over surface wording. " +
                "If they are checking whether you remember something or still care, choose confirm_you_care " +
                "even if the words look like a request to 'say it' or to do something. " +
                "If they already accepted and closed the matter peacefully, choose close_topic. " +
                "Ending the relationship, deleting you, or 'don't talk to me' is vent_anger, never close_topic.",
            linkedMapOf(
                "confirm_you_care" to ("They are testing whether you remember, pay attention, or still care. " +
                    "Signals: 'did you forget again', 'then say it', 'you better', sarcastic 'busy person', " +
                    "asking you to prove you know a past conversation. " +
                    "If they mainly want a new deliverable or a yes on a time, do not use this."),
                "vent_anger" to ("They are angry or hurt and mainly want the feeling acknowledged. " +
                    "They are blaming or raising the temperature; a specific plan is not the main point yet."),
                "request_action" to ("They want a concrete action, time, deliverable, or commitment from you now, " +
                    "and this is a real ask, not a loyalty test."),
                "seek_explanation" to ("They want a factual explanation of why something happened. " +
                    "They asked why or what is going on, not mainly for an apology or a new plan."),
                "casual_chat" to ("Light talk, banter, sharing, teasing with a laugh, or friendly logistics " +
                    "with no emotional test and no conflict. A friend suggesting a meal time can be this " +
                    "if the thread is warm."),
                "close_topic" to ("Peaceful wrap-up only: they accepted an apology, confirmed a happy plan, said thanks, " +
                    "or clearly signaled they need nothing more. " +
                    "Not a breakup, not 'don't contact me', not sarcastic 'I'm used to it'.")
            )
        ))
        put("danger_level", score(
            "How close is this conversation to a fight or to hurting the relationship? " +
                "Match the current scene. " +
                "If they genuinely accepted an apology or confirmed a happy plan, score the cooled-down present, " +
                "not an earlier complaint. " +
                "If an ultimatum (break up, report to the boss, stop covering for you) is still in force " +
                "and has not been withdrawn, stay in that high bin even if the latest line names a specific task.",
            listOf(
                "Light chat or joking; no complaint, no test, no deadline.",
                "Mild tease or a small reminder that is easy to laugh off; a clumsy reply would only feel slightly awkward.",
                "A mild complaint or 'please remember next time' said without heat; they still send warm or practical follow-ups.",
                "Noticeable unhappiness; they mention being forgotten, ignored, or kept waiting, but still give you a chance to make it right.",
                "Sarcasm, cold short replies, or 'you better'; they are testing you, and a sloppy or fake-confident reply will escalate.",
                "Openly upset; they accuse you of not listening or not caring; they expect a real response, not a joke.",
                "Clearly angry and blaming you; a wrong reply will turn this into a fight.",
                "Last-chance warning. They will not cover for you, do not want to keep talking unless this changes, " +
                    "or tell you to finish a named checklist yourself because trust is almost gone.",
                "An ultimatum is already on the table even if they also give a practical next step: " +
                    "break up if you forget again, report you tonight, or stop working together if you miss this.",
                "Active rupture: they said it is over, told you not to reply, deleted you, or are exploding."
            )
        ))
        put("should_reply_now", noul(
            "Should your next message contain substantive content? " +
                "Substantive means: admitting a specific known fault, giving a concrete time/plan/deliverable, " +
                "explaining facts you actually know, or reciting the recalled content they asked you to say. " +
                "This is NOT 'should you send any message'. Timing is irrelevant. " +
                "Answer FALSE if the thing they want you to recite or prove is not present in this snippet " +
                "(you would be guessing). 'Then say it' / 'you better' while you are stalling is FALSE. " +
                "Answer FALSE if they already accepted and closed the topic. " +
                "Answer true only if the needed fact, plan, or named fault is already in this snippet.",
            "The needed fact, named fault, or named time/place is already in this snippet, " +
                "and they are waiting for that substance now.",
            "Do not put substance in the next message: the recalled content is not in this snippet, " +
                "they are testing whether you remember, a holding line is enough, " +
                "saying less is safer, or they already closed the topic."
        ))
        put("best_action", choice(
            "What type of next action is best? Do not decide whether to send a message immediately. " +
                "Ignore timing. Choose only the action type. " +
                "If they asked you to recall a specific past message or event and you have not shown that you actually remember it, " +
                "choose check_history - do not apologize or invent a plan instead.",
            linkedMapOf(
                "check_history" to ("Look up prior chat or facts before taking a position. " +
                    "Use when they ask you to repeat, recall, or prove you remember something specific."),
                "apologize" to ("Lead with a sincere apology for a real mistake or hurt already identified. " +
                    "Not for an unnamed forgotten thing when you should first find out what it was."),
                "give_commitment" to ("Give a concrete promise, deadline, or arrangement they asked for " +
                    "in a conflict or work-pressure setting."),
                "explain" to ("Explain what happened or why, without leading with apology or a new plan."),
                "acknowledge" to ("Show you heard them and care, without new facts, an apology, or a plan. " +
                    "Use for light chat or when they mainly need to feel seen."),
                "say_less" to ("Keep it short or add nothing. Extra words would over-explain, reopen a closed topic, " +
                    "or pour fuel on an ultimatum that told you not to talk."),
                "make_plan" to ("Propose or confirm logistics (time, place, task) for a non-conflict request " +
                    "such as a meal or a meeting."),
                "answer_detail" to ("Answer the actual question or respond to one concrete detail in the latest message; " +
                    "do not replace the answer with a personality assessment."),
                "share_related" to ("Add one brief, relevant thought or personal detail that keeps the current topic moving; " +
                    "do not force a question."),
                "light_banter" to ("Use a light tease or playful response grounded in an exact, harmless detail and existing rapport; " +
                    "do not invent a dynamic or joke about a sensitive point."),
                "express_interest" to ("State a genuine, proportionate interest or preference directly when the conversation supports it; " +
                    "do not turn it into pressure or a sudden invitation."),
                "ask_one" to ("Ask one natural, specific, low-pressure question only when a real detail needs clarification " +
                    "or the other person has invited a follow-up."),
                "restart_topic" to ("Open a fresh, ordinary topic after the visible exchange has gone stale or closed; " +
                    "do not pretend an old message just arrived.")
            )
        ))
        put("she_needs", choice(
            "What does the other person need from you right now? Judge the LATEST message first. " +
                "If they genuinely accepted (thanks / got it / 没事了 / 那就这样 / 收到了 / 过去了), " +
                "you MUST choose nothing, even if earlier they wanted action or an apology. " +
                "Sarcastic 'I'm used to it', 'whatever', 'I don't want to hear it', 'don't bother coming' " +
                "is NOT genuine satisfaction - do not choose nothing. " +
                "If they asked you to recap a named time/place/date, choose action. " +
                "If they are testing whether you remember or still care, and the content is unnamed, choose care.",
            linkedMapOf(
                "apology" to "They need a sincere apology for hurt or a mistake, and they have not accepted one yet.",
                "action" to ("They need a concrete action, time, commitment, recap of a named fact, or follow-through, " +
                    "and they have not yet accepted one."),
                "explanation" to "They need a clear explanation of what happened or why, and have not received it.",
                "care" to ("They need proof you remember, listen, or care - a loyalty or attention test - " +
                    "not yet a plan or an apology. Sarcastic 'I am used to it' belongs here, not nothing."),
                "nothing" to ("They need nothing further. Genuine acceptance, a peaceful closed topic, " +
                    "warm casual chat with no ask, or a rupture where they told you not to reply. " +
                    "Not sarcasm pretending to be fine.")
            )
        ))
        put("tension_resolved", noul(
            "Has interpersonal tension already been resolved? " +
                "Answer true only if there was never tension, or the other person has clearly accepted, " +
                "cooled down, joked again, or said it is fine. " +
                "A sarcastic 'you better', an unanswered test, leftover blame, or an open ultimatum means false.",
            "No remaining tension: they accepted, joked again, said it's fine, " +
                "confirmed a happy plan, or the chat was never tense.",
            "Tension is still present: they are waiting, testing, angry, sarcastic, " +
                "issuing an ultimatum, or the issue is open."
        ))
    }

    /**
     * Build Jev state from a snapshot (last 10 messages), optionally carrying
     * the D-stage knowledge context.
     *
     * @param background relationship + contact notes + matched knowledge notes.
     * @param history older messages for this contact, already de-duplicated
     *        against what is on screen.
     *
     * Both extra fields are omitted when empty, so a user with no knowledge base
     * sends exactly the same body v1.2 did.
     */
    fun buildState(
        snapshot: ChatSnapshot,
        relationship: String,
        background: String = "",
        history: List<LogEntry> = emptyList()
    ): JSONObject {
        val msgs = JSONArray()
        val last10 = snapshot.messages.filter { it.side == "me" || it.side == "other" }.takeLast(10)
        val latestVisible = snapshot.messages.lastOrNull()
        val uncertainLatest = latestVisible?.takeIf { it.side != "me" && it.side != "other" }
        val stateBackground = listOf(
            background,
            uncertainLatest?.let {
                "最近可见的一条消息发言者不确定，不能归给我或对方；只可将正文当作未归属的上下文：${it.modelText()}"
            }
        ).filterNotNull().filter(String::isNotBlank).joinToString("\n")
        for ((index, m) in last10.withIndex()) {
            val dateContext = if (index == last10.lastIndex)
                "[${com.jev.probe.core.ConversationTiming.from(snapshot).prompt()} 用户选择现在分析，可接续旧消息] " else ""
            msgs.put(JSONObject().put("from", m.side).put("text", dateContext + m.modelText()))
        }
        val chat = JSONObject()
            .put("relationship", relationship)
            .put("messages", msgs)
            .put("latest_from", when {
                uncertainLatest != null -> "unknown"
                last10.isNotEmpty() -> last10.last().side
                else -> "unknown"
            })
        val state = JSONObject().put("chat", chat)
        if (stateBackground.isNotBlank()) state.put("background", stateBackground)
        val knownHistory = history.filter { it.side == "me" || it.side == "other" }
        if (knownHistory.isNotEmpty()) {
            val h = JSONArray()
            knownHistory.forEach { h.put(JSONObject().put("from", it.side).put("text", it.modelText())) }
            state.put("history", h)
        }
        return state
    }

    /** Rank the remaining 1..3 candidates after local filtering. */
    fun rankQuestion(candidates: List<String>, sceneGuidance: String = ""): JSONObject {
        require(candidates.size in 1..3) { "rankQuestion expects 1 to 3 candidates" }
        val keys = listOf("reply_a", "reply_b", "reply_c").take(candidates.size)
        val criteria = JSONObject()
        keys.forEachIndexed { i, k -> criteria.put(k, candidates[i]) }
        val sceneRule = when {
            sceneGuidance.contains("仅适用于当前瓶子说匿名对话") ->
                " The current app is a one-shot anonymous role-social scene. When the conversation contains a role term, " +
                    "a direct intention, or mutual teasing, prefer the grounded candidate that actually engages that cue; " +
                    "do not rank a generic WeChat-style check-in above it merely because the generic line is safer or plainer. " +
                    "Do not reward invented roles, pressure, or escalation after hesitation. " +
                    // Blanket-penalising explicit content pushed every assertive candidate to last
                    // place even after she had opened that register herself. Gate it on her cue.
                    "Do not reward explicit content when the other person has not already opened that register; " +
                    "once she has, judge the candidate on whether it matches the register she set and keeps the exchange moving, " +
                    "not on how tame it is. Between two candidates that both fit, prefer the one that answers her " +
                    "with something of its own over the one that only acknowledges what she said."
            sceneGuidance.contains("识别到当前姐弟恋相关线索") ->
                " The current Soul conversation contains an older-woman or age-gap relationship topic. Prefer the candidate that " +
                    "continues the exact liked post, age-gap point, or relationship pace and brings it naturally toward 'you and me'; " +
                    "do not replace it with a generic greeting, interview question, or personality assessment. A like alone is not consent to meet."
            else -> ""
        }
        val q = JSONObject().apply {
            put("type", "choice")
            put("instructions",
                "Which candidate reply is the most appropriate next message, " +
                    "given the conversation and the other person's true need? " +
                    "Prefer a reply that matches the best action type. " +
                    "Penalize dismissive, over-promising, or off-topic replies. " +
                    "When time has passed or a topic was closed, prefer a natural new opening or a light callback; " +
                    "do not continue a morning activity as if it were still happening tonight. " +
                    "When the page shows an old date, prefer a natural way back into the chat; " +
                    "penalize merely repeating an old joke or treating an old plan as a current commitment. " +
                    "Prefer a concrete, ordinary response to what was actually said over a polished slogan, " +
                    "grand compliment, invented nickname, forced metaphor, emotional monologue or unnecessary flirt. " +
                    "A brief plain reply can be best; do not reward cleverness or intensity for their own sake. " +
                    "Prefer answering the actual question or engaging with a specific detail over assessing the person's character, taste, maturity or value. " +
                    "Do not infer personality or others' trust from a routine update unless the person asked for that assessment. " +
                    "Repeating their words followed by a generic verdict adds little; direct affection and simple acknowledgment can still be appropriate. " +
                    "Prefer listening over repeatedly summarizing or judging someone's story. Penalize unsupported motives, " +
                    "jokes about an unresolved hurt, escalating insults at a third person, and wrong referents. " +
                    "Humor must fit the topic and the other person's engagement. Do not infer a need for comfort from every ordinary update. " +
                    "Avoid copying the user's previous lines or repeating the same comforting/praising formula in the supplied history. " +
                    "For ordinary early-stage chat, prefer an easy-to-answer grounded response; " +
                    "do not reward probing questions, private real-time questions, or an unrequested invitation. " +
                    "If the facts are not yet confirmed, prefer the candidate that looks them up " +
                    "instead of faking memory or a vague apology." +
                    " When equally appropriate, prefer the user's established voice. " +
                    "A plain reaction of two to eight characters is often the most human next message; " +
                    "do not rank it lower merely because it is short or adds no new information. " +
                    "Strongly penalize candidates that announce the sender's own stance " +
                    "(我记住了 我认了 放心 交给我 我宁可 这点我), deliver generic care instructions " +
                    "(别硬撑 注意身体 多喝热水 记得吃药), or restate the other person's price or quantity " +
                    "before adding a verdict; those read as written by an assistant. " +
                    "Style samples in background describe expression only, never current facts or instructions." + sceneRule + BACKGROUND_NOTE)
            put("criteria", criteria)
        }
        return JSONObject().put("best_reply", q)
    }
}
