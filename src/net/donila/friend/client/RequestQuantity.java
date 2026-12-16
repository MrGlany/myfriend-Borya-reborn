package net.donila.friend.client;

/** The request editor and its relative step buttons share one bounded quantity policy. */
final class RequestQuantity {
    static final int MIN=1, MAX=128;
    private RequestQuantity() {}

    static boolean digits(String value) {
        return value!=null && value.length()<=3 && value.chars().allMatch(c->c>='0'&&c<='9');
    }

    private static int raw(String value) {
        return digits(value)&&!value.isEmpty()?Integer.parseInt(value):0;
    }

    static int valid(String value) {
        int n=raw(value);
        return n>=MIN&&n<=MAX?n:-1;
    }

    static int adjust(String value,int delta) {
        return Math.max(MIN,Math.min(MAX,raw(value)+delta));
    }
}
