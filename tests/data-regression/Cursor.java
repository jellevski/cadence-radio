package android.database;
public interface Cursor extends java.io.Closeable {
 boolean moveToNext(); int getColumnIndex(String name); int getColumnIndexOrThrow(String name);
 String getString(int index); long getLong(int index); int getInt(int index); void close();
}
