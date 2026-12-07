package net.donila.friend.entity;

import java.util.List;
import net.donila.friend.move.Move;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Route;

/** Route restrictions are independent of movement execution. */
final class RouteConstraints {
    private RouteConstraints() {}
    static Route безПодСебя(Route found) {
        for (int i = 0; i < found.size(); ++i) {
            Move ход = found.move(i);
            if (ход.kind() != Move.Kind.DIG || !ход.to().equals(ход.from().down())) continue;
            return new Route(List.copyOf(found.moves().subList(0, i)), false, found.visited(), true, found.clipped());
        }
        return found;
    }

    static Route безСтройки(Route found) {
        for (int i = 0; i < found.size(); ++i) {
            if (Moves.placed(found.move(i)) == null) continue;
            return new Route(List.copyOf(found.moves().subList(0, i)), false, found.visited(), true, found.clipped());
        }
        return found;
    }

}
