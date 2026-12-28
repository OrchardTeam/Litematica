package fi.dy.masa.eagler;

import java.util.ArrayList;

public class NonNullList<T> extends ArrayList<T> {
    public static <T> NonNullList<T> create() {
        return new NonNullList<>();
    }

    public static <T> NonNullList<T> withSize(int size, T fill) {
        NonNullList<T> list = new NonNullList<>();
        for (int i = 0; i < size; i++) {
            list.add(fill);
        }
        return list;
    }
}
