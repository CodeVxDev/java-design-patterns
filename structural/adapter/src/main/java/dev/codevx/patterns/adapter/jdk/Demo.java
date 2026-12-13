package dev.codevx.patterns.adapter.jdk;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// Run without a build: java src/main/java/dev/codevx/patterns/adapter/jdk/Demo.java
public class Demo {
  public static void main(String[] args) throws IOException {
    // An array that has to pass for a List. The adapter holds the array; it doesn't copy it.
    String[] array = {"a", "b"};
    List<String> list =
        Arrays.asList(array);
    list.set(0, "x"); // array too
    System.out.println("asList is a view: after list.set, the array is " + Arrays.toString(array));
    try {
      list.add("y");    // throws
    } catch (UnsupportedOperationException e) {
      System.out.println("an array can't grow, so add throws " + e.getClass().getSimpleName());
    }
    List<String> copy = new ArrayList<>(list);
    copy.add("y");
    System.out.println("a copy can: " + copy + ", and the array is still " + Arrays.toString(array));

    // A stream of bytes that has to pass for a Reader of characters. Name the charset: it is the translation.
    InputStream bytes = new ByteArrayInputStream("naïve".getBytes(StandardCharsets.UTF_8));
    System.out.println("the stream holds " + bytes.available() + " bytes");
    try (Reader chars =
        new InputStreamReader(bytes, StandardCharsets.UTF_8)) {
      String text = chars.readAllAsString();
      System.out.println("the reader gives " + text.length() + " characters: " + text);
    }
  }
}
