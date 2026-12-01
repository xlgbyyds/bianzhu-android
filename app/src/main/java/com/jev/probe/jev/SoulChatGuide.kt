package com.jev.probe.jev

import com.jev.probe.core.ChatSnapshot

/** Ordinary Soul social chat. No anonymous/role-play relationship is installed here. */
internal object SoulChatGuide {
    const val PREFIX = "Soul社交场景规则："
    const val MARKER = "【Soul本轮接话】"
    private val olderTheme = Regex(
        "姐弟恋|年上|年龄差|比我大|大我\\d{1,2}岁|喜欢.{0,5}(?:姐姐|成熟)|" +
            "(?:姐姐|成熟.{0,2}(?:女人|女生))|(?:我是|当个|做个).{0,3}弟弟"
    )
    private val familyOnly = Regex("我(?:亲|表|堂)?姐|亲姐姐|亲姐|表姐|堂姐|姐姐家|姐姐的(?:孩子|老公)")
    private val entryCue = Regex("点赞|动态|帖子|第[一二三四五六七八九十\\d]+条|哪条|最喜欢|认同|原则")
    private val paceCue = Regex("各忙各的|不黏|不用.{0,3}黏|想见就见|想见.{0,4}直接|主动|偏心|靠近|相处|不让.{0,3}猜")
    private val ageCue = Regex("姐弟恋|年上|年龄差|差.{0,3}岁|大.{0,3}岁|\\d{2}.{0,8}\\d{2}")
    private val meetingCue = Regex("线下|见面|想见|出来|约会|哪天|周末|周[一二三四五六日天]|喝.{0,2}(?:咖啡|东西)|走走")

    internal enum class OlderStage { ENTRY, PACE, AGE_GAP, MEETING, GENERAL }

    /** Detect only a currently relevant older-woman/age-gap thread, not an unrelated family mention. */
    internal fun olderStage(snapshot: ChatSnapshot, opener: Boolean): OlderStage? {
        if (ReplyTurnPolicy.mode(snapshot) != ReplyTurnPolicy.Mode.ORDINARY) return null
        val readable = snapshot.messages.filter { it.kind in setOf(
            com.jev.probe.core.MessageKind.TEXT, com.jev.probe.core.MessageKind.VOICE_TRANSCRIPT) }
        val focus = if (opener) readable.takeLast(6) else readable.takeLast(3)
        val text = focus.joinToString(" ") { it.text }.trim()
        if (text.isBlank() || !olderTheme.containsMatchIn(text)) return null
        val withoutFamily = familyOnly.replace(text, "")
        if (!olderTheme.containsMatchIn(withoutFamily)) return null
        val latest = focus.lastOrNull()?.text.orEmpty()
        // Reply-time routing must be grounded in the current turn. A stale mention of
        // 姐弟恋 in the previous bubbles must not turn an unrelated "今天加班好累"
        // into an age-gap script. Opener routing may deliberately look farther back.
        val latestCarriesThread = olderTheme.containsMatchIn(latest) ||
            ((entryCue.containsMatchIn(latest) || paceCue.containsMatchIn(latest) ||
                meetingCue.containsMatchIn(latest)) && olderTheme.containsMatchIn(text))
        if (!opener && !latestCarriesThread) return null
        return when {
            entryCue.containsMatchIn(latest) || entryCue.containsMatchIn(text) -> OlderStage.ENTRY
            meetingCue.containsMatchIn(latest) -> OlderStage.MEETING
            paceCue.containsMatchIn(latest) -> OlderStage.PACE
            ageCue.containsMatchIn(latest) || ageCue.containsMatchIn(text) -> OlderStage.AGE_GAP
            else -> OlderStage.GENERAL
        }
    }

    internal fun hasContextualPlaybook(snapshot: ChatSnapshot, opener: Boolean): Boolean =
        olderStage(snapshot, opener) != null

    private fun olderWriting(stage: OlderStage, opener: Boolean): String = when (stage) {
        OlderStage.ENTRY -> "当前是由点赞、动态或姐弟恋观点进入的交流。先接她实际认同的那一点，不能退回泛泛问兴趣。" +
            "可参考表达方向：原来你最喜欢的是这条 我也喜欢这种相处；或轻问她看中的是相处节奏还是年龄差。" +
            "不说谢谢点赞，不把一次点赞写成她喜欢用户。"
        OlderStage.PACE -> "当前在聊姐弟恋的相处节奏。把各忙各的、想见就见或主动表达落到我和她可能怎样相处，" +
            "不要评价她成熟懂事。可参考表达方向：平时各忙各的没问题 想对方的时候直接说；" +
            "她正面接住后才可说以后真想见你 我就不跟你绕弯。"
        OlderStage.AGE_GAP -> "当前在聊姐姐、姐弟恋或年龄差。只有对话里确实出现双方年龄或差值，才能使用具体数字。" +
            "可参考表达方向：这个年龄差我觉得刚好 有点姐弟恋也聊得到一起；缺少数字时可说我确实更喜欢成熟一点的 还是看聊不聊得来。" +
            "最多一条轻问她是否介意年龄差，不把年长女性概括成同一种性格。"
        OlderStage.MEETING -> "当前已经谈到见面。普通回复先接她对见面的真实态度；点击帮我开场时可以自然表达想见，" +
            "但不能把含糊说法写成已经答应。可参考衔接：想见就见这条不能只停在动态里；具体时间和活动交给邀约入口按Jev判断落实。"
        OlderStage.GENERAL -> "当前明确在聊姐姐或姐弟恋。不要给普通社交软件招呼，也不要只把姐姐当称呼硬塞进句子。" +
            "一条从她的原话继续，一条自然表达用户偏向成熟年长女性，一条有现成语境才轻逗。"
    } + if (opener) "这是主动开场或续聊：优先沿最近仍有效的姐弟恋话题开口，不重复发布征友广告。" else ""
    fun shouldAnswer(snapshot: ChatSnapshot): Boolean = snapshot.messages.lastOrNull()?.side == "other" &&
        (SocialTutorialGuide.select(snapshot, roles = false)?.id == "style_reset" ||
            Regex("[?？]|(?:吗|么|呢|多大|哪里|什么|咋样)$").containsMatchIn(SocialTutorialGuide.latest(snapshot)))
    fun guidance(snapshot: ChatSnapshot): String {
        val lesson = SocialTutorialGuide.select(snapshot, roles = false)
        val older = olderStage(snapshot, opener = true)
        return PREFIX + "已有联系人记忆与人工关系优先，不因软件名假定陌生、单身或恋人。" +
            "先接明确的兴趣、动态或认识缘由；资料卡是自述，点赞不是喜欢或答应见面。" +
            "只展示本人真实经历，不编收入学历、资产、创业或感情伤史。转微信不改变原有边界，不自动绑定跨App联系人。" +
            "普通回复不强推见面；主动邀约由邀约判断决定，未接招不追问或按天数循环再约。" +
            older?.let { "识别到当前姐弟恋相关线索，按${it.name}阶段选择一段案例，不把整套教程一次塞入回复。" }.orEmpty() +
            lesson?.let { "本轮重点：${it.decision}" }.orEmpty()
    }
    fun replyInstruction(snapshot: ChatSnapshot, scene: String, opener: Boolean): String {
        if (!scene.startsWith(PREFIX)) return ""
        val lesson = SocialTutorialGuide.select(snapshot, roles = false)
        val older = olderStage(snapshot, opener)
        if (lesson == null && older == null) return ""
        return MARKER + older?.let { "姐弟恋阶段=${it.name}。${olderWriting(it, opener)}" }.orEmpty() +
            lesson?.let { "参考类型=${it.id}。${it.writing}" }.orEmpty() +
            if (opener) "若末条是对方尚未回答的问题先答，不强行转成新的招呼；已收尾才沿仍有效的话题续聊。" else ""
    }
    fun invitationInstruction(snapshot: ChatSnapshot, scene: String, action: InvitationAction): String =
        if (scene.startsWith(PREFIX)) "【Soul邀约写法】执行Jev本轮决策，先回应实际条件，不用虚构人设、付款或假承诺推动见面。" +
            olderStage(snapshot, opener = true)?.let {
                "当前有姐弟恋相关上下文。若Jev允许推进，可从双方已经谈过的相处原则落到一次公开、轻量的见面；" +
                    "聊天里确实出现想见就见时，可参考想见就见不能只停在动态里，再接用户真实可用时间。" +
                    "未提供日期、地点或双方同城信息就不编；她含糊时仍按Jev的WAIT、CLARIFY或REFRAME执行。"
            }.orEmpty() +
            SocialTutorialGuide.invitationDetail(snapshot, action) else ""
}
