package teddy.director.client.utils;

import java.util.NoSuchElementException;
import java.util.Objects;

public class CircularStack<T> {
    private final Object[] buf;
    private int head = 0;
    private int size = 0;

    public CircularStack(int capacity) {
        this.buf = new Object[capacity];
    }

    private int realIndex(int index) {
        return (head + index) % buf.length;
    }

    private int realIndexFromNewest(int index) {
        return (head + size - 1 - index) % buf.length;
    }

    public void push(T item) {
        if (size == buf.length) {
            buf[head] = item;
            head = (head + 1) % buf.length;
        } else {
            buf[realIndex(size)] = item;
            size++;
        }
    }

    public T pop() {
        if (size == 0)
            throw new NoSuchElementException();

        int i = realIndex(size - 1);

        @SuppressWarnings("unchecked")
        T item = (T) buf[i];

        buf[i] = null;
        size--;

        return item;
    }

    @SuppressWarnings("unchecked")
    public T get(int index) {
        Objects.checkIndex(index, size);
        return (T) buf[realIndexFromNewest(index)];
    }

    public void clear() {
        head = buf.length;
        size = 0;
    }

    public int size() {
        return size;
    }
}
