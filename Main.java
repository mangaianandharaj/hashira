// // import java.io.*;
// // import java.math.BigInteger;
// // import java.util.*;
// // import java.util.regex.*;

// // public class Main {
// //     // ---------- Data types ----------
// //     static class Share {
// //         int x;             // x-coordinate (the numeric JSON key)
// //         BigInteger y;      // y-value in base-10
// //         Share(int x, BigInteger y) { this.x = x; this.y = y; }
// //     }

// //     // Exact rational arithmetic using BigInteger
// //     static class Fraction {
// //         BigInteger n, d; // numerator, denominator (d>0, always reduced)
// //         Fraction(BigInteger n, BigInteger d) {
// //             if (d.signum() == 0) throw new ArithmeticException("Zero denominator");
// //             if (d.signum() < 0) { n = n.negate(); d = d.negate(); }
// //             BigInteger g = n.gcd(d);
// //             if (!g.equals(BigInteger.ZERO)) { n = n.divide(g); d = d.divide(g); }
// //             this.n = n; this.d = d;
// //         }
// //         static Fraction zero() { return new Fraction(BigInteger.ZERO, BigInteger.ONE); }
// //         static Fraction of(BigInteger n) { return new Fraction(n, BigInteger.ONE); }
// //         Fraction add(Fraction o) { return new Fraction(n.multiply(o.d).add(o.n.multiply(d)), d.multiply(o.d)); }
// //         Fraction mul(Fraction o) { return new Fraction(n.multiply(o.n), d.multiply(o.d)); }
// //         Fraction div(Fraction o) {
// //             if (o.n.signum() == 0) throw new ArithmeticException("Divide by zero");
// //             return new Fraction(n.multiply(o.d), d.multiply(o.n));
// //         }
// //         @Override public boolean equals(Object obj) {
// //             if (!(obj instanceof Fraction)) return false;
// //             Fraction o = (Fraction) obj;
// //             return n.equals(o.n) && d.equals(o.d);
// //         }
// //         @Override public int hashCode() { return Objects.hash(n, d); }
// //         @Override public String toString() {
// //             return d.equals(BigInteger.ONE) ? n.toString() : (n.toString() + "/" + d.toString());
// //         }
// //     }

// //     // ---------- Parsing ----------
// //     static class Parsed {
// //         int n, k;
// //         List<Share> shares = new ArrayList<>();
// //     }

// //     // Convert "value" string in given base to BigInteger (supports bases up to 36)
// //     static BigInteger parseInBase(String s, int base) {
// //         s = s.trim().toLowerCase();
// //         BigInteger res = BigInteger.ZERO, b = BigInteger.valueOf(base);
// //         for (int i = 0; i < s.length(); i++) {
// //             char c = s.charAt(i);
// //             int digit;
// //             if (c >= '0' && c <= '9') digit = c - '0';
// //             else if (c >= 'a' && c <= 'z') digit = 10 + (c - 'a');
// //             else throw new IllegalArgumentException("Bad digit: " + c);
// //             if (digit >= base) throw new IllegalArgumentException("Digit '" + c + "' invalid for base " + base);
// //             res = res.multiply(b).add(BigInteger.valueOf(digit));
// //         }
// //         return res;
// //     }

// //     static Parsed parseJson(String json) {
// //         Parsed out = new Parsed();
// //         Matcher mn = Pattern.compile("\"n\"\\s*:\\s*(\\d+)", Pattern.CASE_INSENSITIVE | Pattern.DOTALL).matcher(json);
// //         if (mn.find()) out.n = Integer.parseInt(mn.group(1));
// //         Matcher mk = Pattern.compile("\"k\"\\s*:\\s*(\\d+)", Pattern.CASE_INSENSITIVE | Pattern.DOTALL).matcher(json);
// //         if (mk.find()) out.k = Integer.parseInt(mk.group(1));

// //         Pattern sharePat = Pattern.compile(
// //             "\"(\\d+)\"\\s*:\\s*\\{\\s*\"base\"\\s*:\\s*\"(\\d+)\"\\s*,\\s*\"value\"\\s*:\\s*\"([0-9a-zA-Z]+)\"\\s*\\}",
// //             Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
// //         Matcher ms = sharePat.matcher(json);
// //         while (ms.find()) {
// //             int x = Integer.parseInt(ms.group(1));
// //             int base = Integer.parseInt(ms.group(2));
// //             String val = ms.group(3);
// //             out.shares.add(new Share(x, parseInBase(val, base)));
// //         }
// //         out.shares.sort(Comparator.comparingInt(s -> s.x));
// //         return out;
// //     }

// //     // ---------- Math: Lagrange at x=0 ----------
// //     static Fraction lagrangeAtZero(List<Share> pts) {
// //         Fraction sum = Fraction.zero();
// //         for (int j = 0; j < pts.size(); j++) {
// //             Share sj = pts.get(j);
// //             Fraction term = Fraction.of(sj.y);
// //             for (int m = 0; m < pts.size(); m++) {
// //                 if (m == j) continue;
// //                 Share sm = pts.get(m);
// //                 BigInteger num = BigInteger.valueOf(-sm.x);
// //                 BigInteger den = BigInteger.valueOf(sj.x - sm.x);
// //                 term = term.mul(new Fraction(num, den));
// //             }
// //             sum = sum.add(term);
// //         }
// //         return sum;
// //     }

// //     // ---------- Combinatorics ----------
// //     static void comb(int start, int depth, int k, List<Share> shares, int[] idx,
// //                      Map<Fraction, List<int[]>> buckets) {
// //         int n = shares.size();
// //         if (depth == k) {
// //             List<Share> pts = new ArrayList<>(k);
// //             for (int i = 0; i < k; i++) pts.add(shares.get(idx[i]));
// //             Fraction sec = lagrangeAtZero(pts);
// //             buckets.computeIfAbsent(sec, _k -> new ArrayList<>()).add(Arrays.copyOf(idx, k));
// //             return;
// //         }
// //         for (int i = start; i <= n - (k - depth); i++) {
// //             idx[depth] = i;
// //             comb(i + 1, depth + 1, k, shares, idx, buckets);
// //         }
// //     }

// //     static Set<Integer> xsOf(List<Share> shares) {
// //         Set<Integer> s = new TreeSet<>();
// //         for (Share sh : shares) s.add(sh.x);
// //         return s;
// //     }

// //     // ---------- Reconstruction ----------
// //     static class Result {
// //         Fraction secret;           // null if undetermined
// //         Set<Integer> goodXs;       // x's that fit the consensus polynomial
// //         Set<Integer> badXs;        // suspected wrong shares
// //     }

// //     static Result recoverSecret(List<Share> shares, int k) {
// //         Result r = new Result();
// //         r.goodXs = new TreeSet<>();
// //         r.badXs = new TreeSet<>();

// //         if (shares.size() < k) { r.secret = null; r.badXs.addAll(xsOf(shares)); return r; }

// //         Map<Fraction, List<int[]>> buckets = new HashMap<>();
// //         comb(0, 0, k, shares, new int[k], buckets);

// //         if (buckets.isEmpty()) { r.secret = null; r.badXs.addAll(xsOf(shares)); return r; }

// //         // pick the secret supported by the most k-combinations (consensus)
// //         Fraction best = null; int bestCount = -1;
// //         for (Map.Entry<Fraction, List<int[]>> e : buckets.entrySet()) {
// //             if (e.getValue().size() > bestCount) { best = e.getKey(); bestCount = e.getValue().size(); }
// //         }
// //         r.secret = best;

// //         // union of shares participating in best combos = good shares
// //         Set<Integer> good = new HashSet<>();
// //         for (int[] combo : buckets.get(best))
// //             for (int i : combo) good.add(shares.get(i).x);
// //         r.goodXs.addAll(good);

// //         Set<Integer> all = xsOf(shares);
// //         all.removeAll(good);
// //         r.badXs.addAll(all);
// //         return r;
// //     }

// //     // ---------- Main ----------
// //     public static void main(String[] args) throws Exception {
// //         // Read entire JSON from stdin
// //         StringBuilder sb = new StringBuilder();
// //         try (BufferedReader br = new BufferedReader(new InputStreamReader(System.in))) {
// //             String line;
// //             while ((line = br.readLine()) != null) sb.append(line).append('\n');
// //         }
// //         String json = sb.toString();

// //         Parsed in = parseJson(json);
// //         Result r = recoverSecret(in.shares, in.k);

// //         if (r.secret == null) {
// //             System.out.println("SECRET: UNDETERMINED");
// //         } else {
// //             System.out.println("SECRET: " + r.secret); // prints integer or reduced fraction
// //         }
// //         System.out.println("GOOD_XS: " + r.goodXs);
// //         System.out.println("BAD_XS: " + r.badXs);
// //     }
// // }


// import java.io.*;
// import java.math.BigInteger;
// import java.nio.file.*;
// import java.util.*;
// import java.util.regex.*;

// public class Main {
//     // ---------- Data types ----------
//     static class Share {
//         int x; BigInteger y;
//         Share(int x, BigInteger y) { this.x = x; this.y = y; }
//     }
//     static class Fraction {
//         BigInteger n,d;
//         Fraction(BigInteger n, BigInteger d) {
//             if (d.signum()==0) throw new ArithmeticException("Zero denominator");
//             if (d.signum()<0) { n=n.negate(); d=d.negate(); }
//             BigInteger g = n.gcd(d); this.n = n.divide(g); this.d = d.divide(g);
//         }
//         static Fraction zero(){ return new Fraction(BigInteger.ZERO, BigInteger.ONE); }
//         static Fraction of(BigInteger n){ return new Fraction(n, BigInteger.ONE); }
//         Fraction add(Fraction o){ return new Fraction(n.multiply(o.d).add(o.n.multiply(d)), d.multiply(o.d)); }
//         Fraction mul(Fraction o){ return new Fraction(n.multiply(o.n), d.multiply(o.d)); }
//         public String toString(){ return d.equals(BigInteger.ONE) ? n.toString() : (n+"/"+d); }
//         @Override public boolean equals(Object o){ if(!(o instanceof Fraction))return false; Fraction f=(Fraction)o; return n.equals(f.n)&&d.equals(f.d); }
//         @Override public int hashCode(){ return Objects.hash(n,d); }
//     }
//     static class Parsed { int n,k; List<Share> shares=new ArrayList<>(); }

//     // ---------- Helpers ----------
//     static void dbg(String s){ System.err.println("[INFO] " + s); }

//     static String clean(String s){
//         // remove BOM, zero-widths, non-breaking spaces, fancy quotes → plain quotes
//         s = s.replace("\uFEFF","").replaceAll("[\\u200B-\\u200D\\u2060\\u00A0]","");
//         s = s.replace('“','"').replace('”','"').replace('’','\'');
//         return s;
//     }
//     static BigInteger parseInBase(String s, int base){
//         s = s.trim().toLowerCase();
//         BigInteger res = BigInteger.ZERO, B = BigInteger.valueOf(base);
//         for(char c: s.toCharArray()){
//             int d = (c>='0'&&c<='9')? c-'0' : (c>='a'&&c<='z')? 10+(c-'a') : -1;
//             if(d<0 || d>=base) throw new IllegalArgumentException("Bad digit '"+c+"' for base "+base);
//             res = res.multiply(B).add(BigInteger.valueOf(d));
//         }
//         return res;
//     }

//     // ---------- Parsing (robust regex) ----------
//     static Parsed parseJson(String raw){
//         String json = clean(raw);
//         Parsed out = new Parsed();

//         Matcher mn = Pattern.compile("\"n\"\\s*:\\s*(\\d+)", Pattern.DOTALL).matcher(json);
//         Matcher mk = Pattern.compile("\"k\"\\s*:\\s*(\\d+)", Pattern.DOTALL).matcher(json);
//         if (mn.find()) out.n = Integer.parseInt(mn.group(1));
//         if (mk.find()) out.k = Integer.parseInt(mk.group(1));

//         // tolerate spaces/newlines between fields inside each share object
//         Pattern sharePat = Pattern.compile(
//             "\"(\\d+)\"\\s*:\\s*\\{\\s*\"base\"\\s*:\\s*\"(\\d+)\"\\s*,\\s*\"value\"\\s*:\\s*\"([0-9A-Za-z]+)\"\\s*\\}",
//             Pattern.DOTALL);
//         Matcher ms = sharePat.matcher(json);
//         while (ms.find()) {
//             int x = Integer.parseInt(ms.group(1));
//             int base = Integer.parseInt(ms.group(2));
//             String val = ms.group(3);
//             out.shares.add(new Share(x, parseInBase(val, base)));
//         }
//         out.shares.sort(Comparator.comparingInt(s -> s.x));
//         return out;
//     }

//     // ---------- Math: Lagrange at x=0 ----------
//     static Fraction lagrangeAtZero(List<Share> pts){
//         Fraction sum = Fraction.zero();
//         for (int j=0;j<pts.size();j++){
//             Share sj = pts.get(j);
//             Fraction term = Fraction.of(sj.y);
//             for (int m=0;m<pts.size();m++){
//                 if (m==j) continue;
//                 Share sm = pts.get(m);
//                 term = term.mul(new Fraction(BigInteger.valueOf(-sm.x), BigInteger.valueOf(sj.x - sm.x)));
//             }
//             sum = sum.add(term);
//         }
//         return sum;
//     }

//     // ---------- Combinations + consensus ----------
//     static Fraction consensusSecret(List<Share> shares, int k){
//         if (shares.size() < k || k<=0) return null;
//         Map<Fraction,Integer> freq = new HashMap<>();
//         int n = shares.size();
//         int[] idx = new int[k];
//         for (int i=0;i<k;i++) idx[i]=i;
//         while (true){
//             ArrayList<Share> pts = new ArrayList<>(k);
//             for (int t: idx) pts.add(shares.get(t));
//             Fraction s = lagrangeAtZero(pts);
//             freq.put(s, freq.getOrDefault(s,0)+1);
//             int p = k-1;
//             while (p>=0 && idx[p]==p+n-k) p--;
//             if (p<0) break;
//             idx[p]++;
//             for (int q=p+1;q<k;q++) idx[q]=idx[q-1]+1;
//         }
//         Fraction best=null; int bestc=-1;
//         for (Map.Entry<Fraction,Integer> e: freq.entrySet()){
//             if (e.getValue()>bestc){ best=e.getKey(); bestc=e.getValue(); }
//         }
//         return best;
//     }

//     // ---------- Main (supports file arg OR stdin) ----------
//     public static void main(String[] args) throws Exception {
//         String json;
//         if (args.length>0) {
//             json = Files.readString(Paths.get(args[0]));
//             dbg("Opened file: " + Paths.get(args[0]).toAbsolutePath());
//         } else {
//             // stdin mode
//             StringBuilder sb = new StringBuilder();
//             try (BufferedReader br = new BufferedReader(new InputStreamReader(System.in))) {
//                 String line; while ((line = br.readLine()) != null) sb.append(line).append('\n');
//             }
//             json = sb.toString();
//             dbg("Read from stdin, bytes=" + json.getBytes().length);
//         }

//         Parsed in = parseJson(json);
//         dbg("Parsed n="+in.n+", k="+in.k+", shares="+in.shares.size());

//         Fraction secret = consensusSecret(in.shares, in.k);
//         if (secret == null) {
//             System.out.println("SECRET: UNDETERMINED");
//             System.out.println("GOOD_XS: []");
//             System.out.println("BAD_XS: []");
//             return;
//         }

//         // Compute which shares align with the consensus (optional)
//         // Quick check: any k-subset that yields the consensus marks those x as "good".
//         Set<Integer> good = new TreeSet<>();
//         int n = in.shares.size();
//         int k = in.k;
//         int[] idx = new int[k];
//         for (int i=0;i<k;i++) idx[i]=i;
//         while (true){
//             ArrayList<Share> pts = new ArrayList<>(k);
//             for (int t: idx) pts.add(in.shares.get(t));
//             if (lagrangeAtZero(pts).equals(secret)) {
//                 for (int t: idx) good.add(in.shares.get(t).x);
//             }
//             int p = k-1;
//             while (p>=0 && idx[p]==p+n-k) p--;
//             if (p<0) break;
//             idx[p]++;
//             for (int q=p+1;q<k;q++) idx[q]=idx[q-1]+1;
//         }
//         Set<Integer> all = new TreeSet<>();
//         for (Share s: in.shares) all.add(s.x);
//         Set<Integer> bad = new TreeSet<>(all); bad.removeAll(good);

//         System.out.println("SECRET: " + secret);
//         System.out.println("GOOD_XS: " + good);
//         System.out.println("BAD_XS: " + bad);
//     }
// }

import java.io.*;
import java.math.BigInteger;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;

public class Main {

    // ---------- Data types ----------
    static class Share {
        int x;
        BigInteger y;
        Share(int x, BigInteger y) { this.x = x; this.y = y; }
    }

    static class Fraction {
        BigInteger n, d;
        Fraction(BigInteger n, BigInteger d) {
            if (d.signum() == 0) throw new ArithmeticException("Zero denominator");
            if (d.signum() < 0) { n = n.negate(); d = d.negate(); }
            BigInteger g = n.gcd(d);
            this.n = n.divide(g);
            this.d = d.divide(g);
        }
        static Fraction zero() { return new Fraction(BigInteger.ZERO, BigInteger.ONE); }
        static Fraction of(BigInteger n) { return new Fraction(n, BigInteger.ONE); }
        Fraction add(Fraction o) { return new Fraction(n.multiply(o.d).add(o.n.multiply(d)), d.multiply(o.d)); }
        Fraction mul(Fraction o) { return new Fraction(n.multiply(o.n), d.multiply(o.d)); }
        public String toString() { return d.equals(BigInteger.ONE) ? n.toString() : (n + "/" + d); }
        @Override public boolean equals(Object obj) {
            if (!(obj instanceof Fraction)) return false;
            Fraction o = (Fraction) obj;
            return n.equals(o.n) && d.equals(o.d);
        }
        @Override public int hashCode() { return Objects.hash(n, d); }
    }

    static class Parsed {
        int n, k;
        List<Share> shares = new ArrayList<>();
    }

    // ---------- Encoding-safe file reading ----------
    static String readTextAuto(Path p) throws Exception {
        byte[] bytes = Files.readAllBytes(p);
        if (bytes.length >= 3 && (bytes[0]&0xFF)==0xEF && (bytes[1]&0xFF)==0xBB && (bytes[2]&0xFF)==0xBF)
            return new String(bytes, StandardCharsets.UTF_8);
        if (bytes.length >= 2 && (bytes[0]&0xFF)==0xFF && (bytes[1]&0xFF)==0xFE)
            return new String(bytes, StandardCharsets.UTF_16LE);
        if (bytes.length >= 2 && (bytes[0]&0xFF)==0xFE && (bytes[1]&0xFF)==0xFF)
            return new String(bytes, StandardCharsets.UTF_16BE);
        int zeros=0, limit=Math.min(bytes.length,4096);
        for(int i=0;i<limit;i++) if(bytes[i]==0) zeros++;
        if(zeros>limit/10) return new String(bytes, StandardCharsets.UTF_16LE);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    static String cleanLooseJson(String s) {
        s = s.replace("\uFEFF","").replaceAll("[\\u200B-\\u200D\\u2060\\u00A0]", "");
        s = s.replace('“','"').replace('”','"').replace('„','"').replace('«','"').replace('»','"');
        s = s.replace('‘','\'').replace('’','\'');
        return s;
    }

    // ---------- Parsing ----------
    static BigInteger parseInBase(String s, int base) {
        s = s.trim().toLowerCase();
        BigInteger res = BigInteger.ZERO, B = BigInteger.valueOf(base);
        for (char c : s.toCharArray()) {
            int digit = (c >= '0' && c <= '9') ? c - '0' :
                        (c >= 'a' && c <= 'z') ? 10 + (c - 'a') : -1;
            if (digit < 0 || digit >= base) throw new IllegalArgumentException("Bad digit '"+c+"' for base "+base);
            res = res.multiply(B).add(BigInteger.valueOf(digit));
        }
        return res;
    }

    static Parsed parseJson(String raw) {
        String json = cleanLooseJson(raw);
        Parsed out = new Parsed();

        Matcher mn = Pattern.compile("\"n\"\\s*:\\s*(\\d+)").matcher(json);
        Matcher mk = Pattern.compile("\"k\"\\s*:\\s*(\\d+)").matcher(json);
        if (mn.find()) out.n = Integer.parseInt(mn.group(1));
        if (mk.find()) out.k = Integer.parseInt(mk.group(1));

        Pattern sharePat = Pattern.compile(
            "\"(\\d+)\"\\s*:\\s*\\{\\s*\"base\"\\s*:\\s*\"(\\d+)\"\\s*,\\s*\"value\"\\s*:\\s*\"([0-9A-Za-z]+)\"\\s*\\}",
            Pattern.DOTALL);
        Matcher ms = sharePat.matcher(json);
        while (ms.find()) {
            int x = Integer.parseInt(ms.group(1));
            int base = Integer.parseInt(ms.group(2));
            String val = ms.group(3);
            out.shares.add(new Share(x, parseInBase(val, base)));
        }
        out.shares.sort(Comparator.comparingInt(s -> s.x));
        return out;
    }

    // ---------- Math: Lagrange at x=0 ----------
    static Fraction lagrangeAtZero(List<Share> pts) {
        Fraction sum = Fraction.zero();
        for (int j=0;j<pts.size();j++) {
            Share sj = pts.get(j);
            Fraction term = Fraction.of(sj.y);
            for (int m=0;m<pts.size();m++) {
                if (m==j) continue;
                Share sm = pts.get(m);
                term = term.mul(new Fraction(BigInteger.valueOf(-sm.x),
                                             BigInteger.valueOf(sj.x - sm.x)));
            }
            sum = sum.add(term);
        }
        return sum;
    }

    // ---------- Consensus ----------
    static Fraction consensusSecret(List<Share> shares, int k) {
        if (shares.size() < k || k<=0) return null;
        Map<Fraction,Integer> freq = new HashMap<>();
        int n = shares.size();
        int[] idx = new int[k];
        for (int i=0;i<k;i++) idx[i]=i;
        while (true) {
            ArrayList<Share> pts = new ArrayList<>(k);
            for (int t: idx) pts.add(shares.get(t));
            Fraction s = lagrangeAtZero(pts);
            freq.put(s, freq.getOrDefault(s,0)+1);
            int p=k-1;
            while(p>=0 && idx[p]==p+n-k) p--;
            if(p<0) break;
            idx[p]++;
            for(int q=p+1;q<k;q++) idx[q]=idx[q-1]+1;
        }
        Fraction best=null; int bestc=-1;
        for (Map.Entry<Fraction,Integer> e : freq.entrySet()) {
            if(e.getValue()>bestc){ best=e.getKey(); bestc=e.getValue(); }
        }
        return best;
    }

    // ---------- Main ----------
    public static void main(String[] args) throws Exception {
        String raw;
        if (args.length > 0) {
            raw = readTextAuto(Paths.get(args[0]));
        } else {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf=new byte[8192]; int r;
            while((r=System.in.read(buf))!=-1) bos.write(buf,0,r);
            raw = bos.toString(StandardCharsets.UTF_8);
        }

        Parsed in = parseJson(raw);
        Fraction secret = consensusSecret(in.shares, in.k);

        if (secret == null) {
            System.out.println("SECRET: UNDETERMINED");
            System.out.println("GOOD_XS: []");
            System.out.println("BAD_XS: []");
            return;
        }

        // Mark good/bad shares
        Set<Integer> good = new TreeSet<>();
        int n=in.shares.size(), k=in.k;
        int[] idx=new int[k];
        for(int i=0;i<k;i++) idx[i]=i;
        while(true){
            ArrayList<Share> pts=new ArrayList<>(k);
            for(int t: idx) pts.add(in.shares.get(t));
            if(lagrangeAtZero(pts).equals(secret)) {
                for(int t: idx) good.add(in.shares.get(t).x);
            }
            int p=k-1;
            while(p>=0 && idx[p]==p+n-k) p--;
            if(p<0) break;
            idx[p]++;
            for(int q=p+1;q<k;q++) idx[q]=idx[q-1]+1;
        }
        Set<Integer> all = new TreeSet<>(); for(Share s:in.shares) all.add(s.x);
        Set<Integer> bad = new TreeSet<>(all); bad.removeAll(good);

        System.out.println("SECRET: " + secret);
        System.out.println("GOOD_XS: " + good);
        System.out.println("BAD_XS: " + bad);
    }
}
