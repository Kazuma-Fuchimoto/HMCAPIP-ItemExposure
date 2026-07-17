package analysis;


import util.FileOpen;

import java.lang.Runtime;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.function.DoubleConsumer;

import org.apache.commons.math3.stat.*;
import org.apache.commons.math3.stat.descriptive.SynchronizedSummaryStatistics;
import org.apache.commons.math3.stat.descriptive.*;

import static org.apache.commons.math3.stat.StatUtils.normalize;

public class CalcItemExposure {
    private static String TARGET_DIR = "//";

    private Random RANDOM = new Random();

    public class ItemExposure {
        int itemExposure;

        ItemExposure() {
            this.itemExposure = 0;
        }

        public void add() {
            this.itemExposure += 1;
        }
    }

    public class ItemExposureDescribeTimeSequence {
        double itemExposureMean;
        double itemExposureSd;
        double itemExposureMax;
        double itemExposureMin;
    }

    public class ItemExposureNormalizePenalty {
        int times;
        int itemNo;
        double itemExposure;
        double itemExposureNormalize;
        double lambda;
        double penaltyDec;
        double penaltyStoch;
    }

    public class ItemExposureMeanTimeSequence {
        double itemExposureMean;
        double itemExposureMax;
        double itemExposureMin;
    }

    public class Result {
        int noOfTests;
        double avgOC;
        Double stdOC;
        Double minOC;
        Double maxOC;
    }

    String s;
    boolean singleFunc;
    String dbName;
    double a;
    double b;
    double c;
    String outS;
    Map<String, ItemExposure> itemExposureMap;
    Map<String, Integer> itemExposureTimeSequenceMap;
    Map<String, Integer> itemSeqMap;
    Map<Integer, ItemExposureDescribeTimeSequence> itemExposureDescribeTimeSequenceMap;
    Map<Integer, ItemExposureMeanTimeSequence> itemExposureMeanTimeSequence;
    ArrayList<ItemExposureNormalizePenalty> itemExposureNormalizePenaltyArray;
    Result result;
    String file_name_abs;
    String file_name;
    String folder_name;

    CalcItemExposure(String _s, boolean _multiFunc, String _dbName, double _a, double _b, double _c, String file_name_abs, String file_name, String folder_name) {
        this.s = _s;
        this.singleFunc = !_multiFunc;
        this.dbName = _dbName;
        this.a = _a;
        this.b = _b;
        this.c = _c;
        this.itemExposureMap = new LinkedHashMap<>();
        this.itemExposureTimeSequenceMap = new LinkedHashMap<>();
        this.itemExposureDescribeTimeSequenceMap = new LinkedHashMap<>();
        this.itemExposureMeanTimeSequence = new LinkedHashMap<>();
        this.itemSeqMap = new LinkedHashMap<>();
        this.itemExposureNormalizePenaltyArray = new ArrayList<>();
        this.result = new Result();
        this.file_name_abs = file_name_abs;
        this.file_name = file_name;
        this.folder_name = folder_name;
    }

    public void analyse() {
        this.readItemPool();
        this.readTests();
        this.outputResult();
        this.outputItemExposureResult();
        this.outputItemExposureTimeSequenceResult();
        this.outputItemExposureMeanTimeSequenceResult();

        System.out.println("s: " + this.s + " is end");
    }

    private void readItemPool() {
        String[][] data = FileOpen.loadDataString("ItemDB//" + this.dbName + ".csv");
        for (int i = 0; i < data.length; i++) {
            String item = data[i][0];
            this.itemExposureMap.put(item, new ItemExposure());
            this.itemExposureTimeSequenceMap.put(item, 0);
            this.itemSeqMap.put(item, i);
        }
        if (this.dbName == "0978") {
            this.itemExposureMap.remove("A0046");
            this.itemExposureTimeSequenceMap.remove("A0046");
        }
    }

    public void readTests() {
        //String fileName = TARGET_DIR + "a" + this.a + "_b" + this.b + "_c" + this.c + "_" + this.dbName + "_OC_5.csv";
        String fileName = this.file_name_abs;
        String[][] data = FileOpen.loadDataString(fileName);
        this.result.noOfTests = data.length;

        SynchronizedSummaryStatistics stats = new SynchronizedSummaryStatistics();

        ArrayList<BitSet> tests = new ArrayList<>();
        double total = 0.0;
        double totalCard = 0.0;
        for (int j = 14; j < data.length - 1; j++) {
            int k = 0;
            BitSet test = new BitSet();
            for (int i = 0; i < data[j].length; i++) {
                String item = data[j][i];
                this.itemExposureMap.get(item).add();
                this.itemExposureTimeSequenceMap.replace(
                        item, this.itemExposureMap.get(item).itemExposure);
                int seq = this.itemSeqMap.get(item).intValue();
                test.set(seq);
            }
            for (BitSet t : tests) {
                BitSet cloneTest = (BitSet) t.clone();
                cloneTest.and(test);
//                System.out.println(cloneTest.cardinality());
                totalCard += cloneTest.cardinality();
                total += 1;
                stats.addValue(Double.valueOf(cloneTest.cardinality()));
            }
            tests.add(test);

            this.describeItemExposure(j, this.itemExposureTimeSequenceMap.values());
//            this.normalizePenalty(j, this.itemExposureTimeSequenceMap.values());

            if (j % 10000 == 0) {
                System.out.print("|");
            }
        }
        System.out.println("平均重複数：" + totalCard / total);
        this.result.avgOC = stats.getMean();
        this.result.stdOC = stats.getStandardDeviation();
        this.result.minOC = stats.getMin();
        this.result.maxOC = stats.getMax();

        for (int j = 14; j < data.length - 1; j++) {
            int ie_sum = 0;
            int ie_max = 0;
            int ie_min = 0;
            for (int i = 0; i < data[j].length; i++) {
                String item = data[j][i];
                int ie = this.itemExposureMap.get(item).itemExposure;
                ie_sum += ie;
                if (ie_max < ie) {
                    ie_max = ie;
                } else if (ie < ie_min) {
                    ie_min = ie;
                } else if (ie_min == 0) {
                    ie_min = ie;
                }

                ItemExposureMeanTimeSequence iemt = new ItemExposureMeanTimeSequence();
                iemt.itemExposureMean = ie_sum / data[j].length;
                iemt.itemExposureMax = ie_max;
                iemt.itemExposureMin = ie_min;

                this.itemExposureMeanTimeSequence.put(j, iemt);
            }
        }
    }

    public void outputItemExposureMeanTimeSequenceResult() {

        try {
            //String fileName = TARGET_DIR + "ObjFunc_item_exposure_time_sequence_" + "a" + this.a + "_b" + this.b + "_c" + this.c + "_" + this.dbName + "_OC_5.csv";
            String dir_name = this.folder_name + "//item_exposure_mean_time_sequence";
            Path fp = Paths.get(dir_name);
            try {
                Files.createDirectory(fp);
            } catch (IOException e) {
                System.out.println(e);
            }

            String fileName = dir_name + "//" + this.file_name;

            // 出力ファイルの作成
            FileWriter f = new FileWriter(fileName, false);
            PrintWriter p = new PrintWriter(new BufferedWriter(f));

            for (Iterator itr = this.itemExposureMeanTimeSequence.values().iterator(); itr.hasNext(); ) {
                ItemExposureMeanTimeSequence describe = (ItemExposureMeanTimeSequence) itr.next();
                p.print(describe.itemExposureMean);
                p.print(",");
                p.print(describe.itemExposureMax);
                p.print(",");
                p.println(describe.itemExposureMin);
            }

            // ファイルに書き出し閉じる
            p.close();

            System.out.println("ファイル出力完了！");

        } catch (Exception ex) {
            ex.printStackTrace();
        }

    }


    public void outputItemExposureResult() {

        File file = new File(folder_name);

        try {
            //String fileName = TARGET_DIR + "ObjFunc_item_exposure_" + "a" + this.a + "_b" + this.b + "_c" + this.c + "_" + this.dbName + "_OC_5.csv";
            String dir_name = this.folder_name + "//item_exposure";
            Path fp = Paths.get(dir_name);
            try {
                Files.createDirectory(fp);
            } catch (IOException e) {
                System.out.println(e);
            }

            String fileName = dir_name + "//" + this.file_name;
            // 出力ファイルの作成
            FileWriter f = new FileWriter(fileName, false);
            PrintWriter p = new PrintWriter(new BufferedWriter(f));

            for (Iterator itr = this.itemExposureMap.entrySet().iterator(); itr.hasNext(); ) {
                Map.Entry entry = (Map.Entry) itr.next();
                String key = (String) entry.getKey();
                ItemExposure itemExposure = (ItemExposure) entry.getValue();
                p.print(key);
                p.print(",");
                p.println(itemExposure.itemExposure);
            }

            // ファイルに書き出し閉じる
            p.close();

            System.out.println("ファイル出力完了！");

        } catch (Exception ex) {
            ex.printStackTrace();
        }

    }

    public void outputItemExposureTimeSequenceResult() {

        try {
            //String fileName = TARGET_DIR + "ObjFunc_item_exposure_time_sequence_" + "a" + this.a + "_b" + this.b + "_c" + this.c + "_" + this.dbName + "_OC_5.csv";
            String dir_name = this.folder_name + "//item_exposure_time_sequence";
            Path fp = Paths.get(dir_name);
            try {
                Files.createDirectory(fp);
            } catch (IOException e) {
                System.out.println(e);
            }

            String fileName = dir_name + "//" + this.file_name;

            // 出力ファイルの作成
            FileWriter f = new FileWriter(fileName, false);
            PrintWriter p = new PrintWriter(new BufferedWriter(f));

            ItemExposureDescribeTimeSequence lst_describe = new ItemExposureDescribeTimeSequence();
            for (Iterator itr = this.itemExposureDescribeTimeSequenceMap.values().iterator(); itr.hasNext(); ) {
                ItemExposureDescribeTimeSequence describe = (ItemExposureDescribeTimeSequence) itr.next();
                p.print(describe.itemExposureMin);
                p.print(",");
                p.print(describe.itemExposureMax);
                p.print(",");
                p.print(describe.itemExposureMean);
                p.print(",");
                p.println(describe.itemExposureSd);
                lst_describe = describe;
            }

            // ファイルに書き出し閉じる
            p.close();

            this.outputItemExposureTimeSequenceResult(lst_describe);

            System.out.println("ファイル出力完了！");

        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    public void outputItemExposureTimeSequenceResult(ItemExposureDescribeTimeSequence lst_describe) {
        try {
            String dir_name = this.folder_name + "//item_exposure_describe";
            Path fp = Paths.get(dir_name);
            try {
                Files.createDirectory(fp);
            } catch (IOException e) {
                System.out.println(e);
            }

            String fileName = dir_name + "//" + this.file_name;

            // 出力ファイルの作成
            FileWriter f = new FileWriter(fileName, false);
            PrintWriter p = new PrintWriter(new BufferedWriter(f));

            p.print("noTests");
            p.print(",");
            p.print("itemExposureMin");
            p.print(",");
            p.print("itemExposureMax");
            p.print(",");
            p.print("itemExposureMean");
            p.print(",");
            p.println("itemExposureSd");

            p.print(this.result.noOfTests);
            p.print(",");
            p.print(lst_describe.itemExposureMin);
            p.print(",");
            p.print(lst_describe.itemExposureMax);
            p.print(",");
            p.print(lst_describe.itemExposureMean);
            p.print(",");
            p.println(lst_describe.itemExposureSd);

            // ファイルに書き出し閉じる
            p.close();

            System.out.println("ファイル出力完了！");
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    public void outputItemExposurePenalty(ArrayList<ItemExposureNormalizePenalty> penalties, boolean first) {

        try {
            //String fileName = TARGET_DIR + "ObjFunc_item_exposure_time_sequence_" + "a" + this.a + "_b" + this.b + "_c" + this.c + "_" + this.dbName + "_OC_5.csv";
            String dir_name = this.folder_name + "//item_exposure_penalty";
            Path fp = Paths.get(dir_name);
            try {
                Files.createDirectory(fp);
            } catch (IOException e) {
                //System.out.println(e);
            }

            String fileName = dir_name + "//" + this.file_name;

            // 出力ファイルの作成
            FileWriter f = new FileWriter(fileName, !first);
            PrintWriter p = new PrintWriter(new BufferedWriter(f));

            int idx = 1;
            if (first) {
                p.println("テスト構成Idx,項目id,露出数,標準化露出数,乱数,Dec,Stoch,proposal-Dec,proposal-Stoch,proposal-DecStoch");
            }
            for (ItemExposureNormalizePenalty penalty : penalties) {
                p.print(penalty.times);
                p.print(",");
                p.print(penalty.itemNo);
                p.print(",");
                p.print(penalty.itemExposure);
                p.print(",");
                p.print(penalty.itemExposureNormalize);
                p.print(",");
                p.print(penalty.lambda);
                p.print(",");
                p.print(penalty.penaltyDec);
                p.print(",");
                p.print(penalty.penaltyStoch);
                p.print(",");
                p.print(penalty.lambda - penalty.penaltyDec);
                p.print(",");
                p.print(penalty.lambda - penalty.penaltyStoch);
                p.print(",");
                p.println(penalty.lambda - penalty.penaltyDec - penalty.penaltyStoch);
                idx++;
            }

            // ファイルに書き出し閉じる
            p.close();

        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }


    public void outputResult() {
        try {
            //String fileName = TARGET_DIR + "ObjFunc_result_" + "a" + this.a + "_b" + this.b + "_c" + this.c + "_" + this.dbName + "_OC_5.csv";
            String dir_name = this.folder_name + "//result";
            Path fp = Paths.get(dir_name);
            try {
                Files.createDirectory(fp);
            } catch (IOException e) {
                System.out.println(e);
            }

            String fileName = dir_name + "//" + this.file_name;
            // 出力ファイルの作成
            FileWriter f = new FileWriter(fileName, false);
            PrintWriter p = new PrintWriter(new BufferedWriter(f));

            p.print("No. tests");
            p.print(",");
            p.println(this.result.noOfTests);
            p.print("Avg. OC");
            p.print(",");
            p.println(this.result.avgOC);
            p.print("Std. OC");
            p.print(",");
            p.println(this.result.stdOC);
            p.print("Min. OC");
            p.print(",");
            p.println(this.result.minOC);
            p.print("Max. OC");
            p.print(",");
            p.println(this.result.maxOC);

            // ファイルに書き出し閉じる
            p.close();

            System.out.println("ファイル出力完了！");

        } catch (Exception ex) {
            ex.printStackTrace();
        }

    }

    private void describeItemExposure(int times, Collection<Integer> _itemExposures) {
        final double[] itemExposure = new double[_itemExposures.size()];
        int idx = 0;
        for (Iterator itr = _itemExposures.iterator(); itr.hasNext(); ) {
            itemExposure[idx] = (Integer) itr.next();
            idx++;
        }
        this.itemExposureDescribeTimeSequenceMap.put(times, new ItemExposureDescribeTimeSequence());
        this.itemExposureDescribeTimeSequenceMap.get(times).itemExposureMin = StatUtils.min(itemExposure);
        this.itemExposureDescribeTimeSequenceMap.get(times).itemExposureMax = StatUtils.max(itemExposure);
        this.itemExposureDescribeTimeSequenceMap.get(times).itemExposureMean = StatUtils.mean(itemExposure);
        this.itemExposureDescribeTimeSequenceMap.get(times).itemExposureSd = Math.sqrt(StatUtils.variance(itemExposure));
    }

    private double[] logistic(double[] targets) {
        double a = 1.0;
        double b = 1.0;
        //double c = 1.0;
        double c = -1.0;

        double[] rets = new double[targets.length];
        for (int idx = 0; idx < targets.length; idx++) {
            rets[idx] = a / (b + Math.pow(Math.E, c * targets[idx]));
        }
        return rets;
    }

    private void normalizePenalty(int times, Collection<Integer> _itemExposures) {
        final int itemBankSize = _itemExposures.size();
        final double[] itemExposure = new double[itemBankSize];
        int idx = 0;
        for (Iterator itr = _itemExposures.iterator(); itr.hasNext(); ) {
            itemExposure[idx] = (Integer) itr.next();
            idx++;
        }

        final double[] normalizeItemExposure = normalize(itemExposure);
        final double[] logistic = this.logistic(normalizeItemExposure);
        final double[] random = new double[itemBankSize];
        final double[] penalty = new double[itemBankSize];
        for (int i = 0; i < itemBankSize; i++) {
            random[i] = RANDOM.nextDouble();
            if (RANDOM.nextDouble() < logistic[i]) {
                penalty[i] = 2.0;
            } else {
                penalty[i] = 0;
            }
        }

        ArrayList<ItemExposureNormalizePenalty> penalties = new ArrayList<>();
        for (int i = 0; i < itemBankSize; i++) {
            ItemExposureNormalizePenalty ienp = new ItemExposureNormalizePenalty();
            ienp.itemNo = i;
            ienp.itemExposure = itemExposure[i];
            ienp.itemExposureNormalize = normalizeItemExposure[i];
            ienp.lambda = random[i];
            ienp.penaltyDec = logistic[i];
            ienp.penaltyStoch = penalty[i];
            penalties.add(ienp);
        }
        this.outputItemExposurePenalty(penalties, times == 14);
    }


    public static void main(String[] args) {
        String[] querySet = {"0978"};
        // , "1000", "2000"
        String[] folder_name = {"amd6"};
        //{"amd1", "amd2", "amd3", "amd4", "amd5", "amd6", "amd7", "amd8", "amd9", "amd10", "amd11", "amd12", "amd13", "amd14", "amd15", "amd16"}
        //{"amd11", "amd12", "amd13", "amd14", "amd15", "amd16", "amd17", "amd18", "amd19", "amd20"}
//        String[] folder_name = {"LogisticStochCopy"};
        for (String query : querySet) {
            for (String fn : folder_name) {
                File file = new File("analysis//ItemExposure//" + fn);
                Path fp = Paths.get(file.getAbsolutePath() + "//test");
                try {
                    Files.createDirectory(fp);
                } catch (IOException e) {
                    System.out.println(e);
                }

                //File files[] = file.listFiles(new FilenameFilterExtension(query + "_0000"));
                File files[] = file.listFiles(new FilenameFilterExtension(query + "_0000"));
                //File files[] = file.listFiles((dir, name) -> name.contains(query));

                for (int i = 0; i < files.length; i++) {
                    System.out.println(files[i].getName());
                    String dbName = "";
                    switch (query) {
                        case "0978":
                            dbName = "0978_0000";
                            break;
                        case "2000":
                            dbName = "2000_0000";
                            break;
                        case "1000":
                            dbName = "science_1000";
                            break;
                    }

                    CalcItemExposure cie = new CalcItemExposure(files[i].getAbsolutePath(), false
                            , dbName, 1, 1.0, 1.0, files[i].getAbsolutePath(), files[i].getName(), file.getAbsolutePath());
                    cie.analyse();
                    Runtime r = Runtime.getRuntime();
                    r.gc();
                    System.out.println("fin");
                }
            }
        }
    }
}

class FilenameFilterExtension implements FilenameFilter {
    private String query;

    FilenameFilterExtension(String _query) {
        this.query = _query;
    }

    @Override
    public boolean accept(File pathname, String name) {
        if (name.indexOf(this.query) != -1) {
            return true;
        } else {
            return false;
        }
    }
}
