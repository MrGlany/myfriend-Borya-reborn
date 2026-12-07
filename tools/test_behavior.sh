#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
javac --release 21 -encoding UTF-8 -d "$tmp" \
    src/net/donila/friend/task/Task.java \
    src/net/donila/friend/task/Tasks.java \
    src/net/donila/friend/task/TaskBackoff.java \
    src/net/donila/friend/task/CombatMemory.java \
    src/net/donila/friend/task/BehaviorTicks.java \
    src/net/donila/friend/task/TaskOrder.java \
    src/net/donila/friend/skills/ProfileContext.java \
    tests/behavior/stubs/net/donila/friend/McFriend.java \
    tests/behavior/stubs/net/donila/friend/entity/BoryaEntity.java \
    tests/behavior/stubs/net/donila/friend/task/TaskStubs.java \
    tests/behavior/net/donila/friend/task/CombatMemoryRegression.java \
    tests/behavior/net/donila/friend/task/BehaviorRegression.java \
    tests/behavior/net/donila/friend/skills/ProfileContextRegression.java
java -cp "$tmp" net.donila.friend.task.BehaviorRegression
java -cp "$tmp" net.donila.friend.skills.ProfileContextRegression
java -cp "$tmp" net.donila.friend.task.CombatMemoryRegression

javac --release 21 -encoding UTF-8 -d "$tmp" \
    src/net/donila/friend/debug/AsyncActionWriter.java \
    tests/behavior/net/donila/friend/debug/AsyncActionWriterRegression.java
java -cp "$tmp" net.donila.friend.debug.AsyncActionWriterRegression

javac --release 21 -encoding UTF-8 -d "$tmp" \
    src/net/donila/friend/okno/VisibilityFlood.java \
    tests/behavior/net/donila/friend/okno/VisibilityFloodRegression.java
java -cp "$tmp" net.donila.friend.okno.VisibilityFloodRegression

javac --release 21 -encoding UTF-8 -d "$tmp" \
    src/net/donila/friend/move/RouteFailureMemory.java \
    tests/behavior/net/donila/friend/move/RouteFailureMemoryRegression.java
java -cp "$tmp" net.donila.friend.move.RouteFailureMemoryRegression

javac --release 21 -encoding UTF-8 -d "$tmp" \
    src/net/donila/friend/home/HomeScanBudget.java \
    tests/behavior/net/donila/friend/home/HomeScanBudgetRegression.java
java -cp "$tmp" net.donila.friend.home.HomeScanBudgetRegression
