"""Shared explicit dialogue additions approved for repair, gardening, construction and social reactions."""
ORIGINAL_DIALOGUE_COUNT = 968
APPROVED_DIALOGUE_ADDITIONS = {
    f"assets/mcfriend/{directory}/{kind}.md"
    for directory in ("lines", "lines_en")
    for kind in (
        "mine_request_accept", "mine_request_cancel", "mine_request_partial", "mine_request_complete",
        "garden_repair_hoe", "garden_repair_seed", "build_tool_missing",
        "grove_pause", "grove_resume",
        "nether_piglin_angry", "nether_zpiglin_angry", "nether_enderman_angry",
        "nether_enter", "nether_return", "nether_portal_ready", "nether_portal_fear", "nether_lava", "nether_glowstone", "nether_quartz", "nether_gold", "nether_crimson", "nether_warped", "nether_soul_sand", "nether_basalt", "nether_blackstone", "nether_netherrack", "nether_ambient", "nether_wait", "cave_exit_think", "piglin", "piglin_brute", "zombified_piglin", "hoglin", "zoglin", "strider", "blaze", "ghast", "magma_cube", "wither_skeleton", "skeleton", "enderman", "wither",
        "crater_offer", "crater_missing", "crater_done",
        "pit_accept", "pit_refuse", "pit_done", "pit_rain_wait",
        "pit_busy", "pit_changed", "pit_need_dirt", "pit_need_deep", "pit_need_both",
        "home_repair_start", "home_repair_done", "home_repair_missing",
        "idle_thought", "idle_crop_ripe", "idle_crop_growing",
        "idle_animal_baby", "idle_animal_tame", "idle_animal_near", "idle_shift_hello",
    )
}
EXPECTED_DIALOGUE_COUNT = ORIGINAL_DIALOGUE_COUNT + len(APPROVED_DIALOGUE_ADDITIONS)

# Owner-approved correction of experienced mining invitations (2026-12-12).
# Pin exact Git blob hashes: arbitrary subsequent edits are still rejected.
APPROVED_DIALOGUE_REVISIONS = {
    "assets/mcfriend/lines/ask_mine_day.md": "5a5861108bf7110d61b5d3fbeec0eab4259893a8",
    "assets/mcfriend/lines/ask_mine_day_no.md": "e43d73c1d7a2fe58a909ca8e3396031c016e9ad7",
    "assets/mcfriend/lines/ask_mine_day_yes.md": "9564d8a70c071d00e4f97214c0615660a8a36e6c",
    "assets/mcfriend/lines/mine_ask_along.md": "e06638c0ac37e11bd48ad93940eba10a13c80c86",
    "assets/mcfriend/lines/mine_ask_no.md": "a9fbfc7847d8ebba50bf92a60a7c2afccb92ca6b",
    "assets/mcfriend/lines/mine_ask_yes.md": "040fc71559a419ba5eb50d985718beac38f0e8ea",
    "assets/mcfriend/lines_en/ask_mine_day.md": "a5bca63f8700b80cf57fb547ea902faa6b6e2278",
    "assets/mcfriend/lines_en/ask_mine_day_no.md": "9f27bca5281a05ee4d53cbc456202d77c439affc",
    "assets/mcfriend/lines_en/ask_mine_day_yes.md": "941f87cea24c2aad9bfd2b91c15a09582ec6da0d",
    "assets/mcfriend/lines_en/mine_ask_along.md": "83466246be5d537e25a8fd1eb410dfa6b2cb4ccd",
    "assets/mcfriend/lines_en/mine_ask_no.md": "0c3e136578a2001654d136a3fac3776478f99787",
    "assets/mcfriend/lines_en/mine_ask_yes.md": "3516ca7236b1171c5418e9f32766f40d845d0ced",
}
