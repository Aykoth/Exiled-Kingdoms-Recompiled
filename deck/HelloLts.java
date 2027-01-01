/** Stands in for the PS5 journal: the log goes to standard output, which Start sends to a file. */
public final class HelloLts { public static void mark(int n,String s){System.out.println(System.currentTimeMillis()%100_000_000/1000.0+" "+s);} }
