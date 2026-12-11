"""Shared explicit dialogue additions approved for repair, gardening and social reactions."""
ORIGINAL_DIALOGUE_COUNT = 968
APPROVED_DIALOGUE_ADDITIONS = {
    f"assets/mcfriend/{directory}/{kind}.md"
    for directory in ("lines", "lines_en")
    for kind in (
        "garden_repair_hoe", "garden_repair_seed",
        "grove_pause", "grove_resume",
        "nether_piglin_angry", "nether_zpiglin_angry", "nether_enderman_angry",
        "nether_enter", "nether_return", "nether_portal_ready", "nether_portal_fear", "nether_lava", "nether_glowstone", "nether_quartz", "nether_gold", "nether_crimson", "nether_warped", "nether_soul_sand", "nether_basalt", "nether_blackstone", "nether_netherrack", "nether_ambient", "nether_wait", "cave_exit_think", "piglin", "piglin_brute", "zombified_piglin", "hoglin", "zoglin", "strider", "blaze", "ghast", "magma_cube", "wither_skeleton", "skeleton", "enderman", "wither",
        "crater_offer", "crater_missing", "crater_done",
        "pit_accept", "pit_refuse", "pit_done",
        "pit_busy", "pit_changed", "pit_need_dirt", "pit_need_deep", "pit_need_both",
        "home_repair_start", "home_repair_done", "home_repair_missing",
        "idle_thought", "idle_crop_ripe", "idle_crop_growing",
        "idle_animal_baby", "idle_animal_tame", "idle_animal_near", "idle_shift_hello",
    )
}
EXPECTED_DIALOGUE_COUNT = ORIGINAL_DIALOGUE_COUNT + len(APPROVED_DIALOGUE_ADDITIONS)
