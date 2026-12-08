package net.donila.friend.task;

/** Local wood drops, including those that fall after the original tree was cut. */
final class TreeDropSweep extends NearbyDropPickup {
    TreeDropSweep() { super(item -> Wood.упавшееСДерева(item.getStack())); }
}
