package net.lifeupapp.lifeup.http.service

// Older clients must not infer support for a new cursor column from an unrelated version number.
private val supportedPhoneCapabilities = setOf(
    "achievement.claim_only",
    "achievement.condition_ids",
    "achievement.secret_masked",
    "backup.import_legacy",
    "backup.options",
    "complete.freeze",
    "edit_task.auto_start",
    "edit_task.clear_background",
    "edit_task.clear_reminder",
    "edit_task.clear_repeat_end",
    "feeling.edit_fields",
    "feeling.image_patch",
    "history.search",
    "item.clear_desc",
    "item.inventory",
    "item.profile_guard",
    "item.purchase_preview",
    "item.relist",
    "item.upload_media",
    "level_define.source",
    "pomodoro.client_record_id",
    "pomodoro.expected_session_id",
    "pomodoro.include_start",
    "pomodoro.link_only",
    "skill.clear_desc",
    "skill.include_hidden",
    "synthesis_formula.metadata",
    "task.auto_rewards",
    "task.edit_fields",
    "task.relative_reminder",
    "task.repeat_end_mode",
    "task_template.apply",
    "task_template.patch",
    "task_template.preview",
)

internal fun cloudCapabilities(phone: List<String>): List<String> =
    phone.filter { it in supportedPhoneCapabilities } + "cloud.batch_results"
