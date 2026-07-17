package basis;

import logic.*;
import org.apache.commons.math3.stat.descriptive.SynchronizedSummaryStatistics;
import util.*;
import basis.EnumerationType.MethodName;

import java.io.PrintWriter;
import java.lang.reflect.Array;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import java.net.InetAddress;
import java.net.UnknownHostException;

/*
import org.apache.commons.math3.stat.*;
 */

public class BaseTester extends Thread implements ITester {
    public static class TestConstrain {
        public String Size;
        public String ItemBankName;
        public String ConstrainCsv;
        public EnumerationType.MethodName _MethodName;
        public double TimeOver;

        public int ParallelNumber;  //HybridRBPParallel
        public int ThreadNumber;
        public EnumerationType.ParallelSearchType SearchType;

        public boolean SgNonUse;
        public int subGraphSize;
        public boolean ipInitLb;

        public double r_max;
        public double omega;
        public double beta;

        public int penalty_ptn;
    }

    public static class TestConstrains {
        public static ArrayList<TestConstrain> _TestConstrains;

        static {
            _TestConstrains = new ArrayList<>();
            TestConstrain constrain;

            double timeOver_1 = 1000.0 * 60 * 60 * 24;  //Readするため。

            /**
             * 0: Only random variables
             * 1: Det (Logistic)
             * 2: Stoch (Logistic)
             * 3: Det + Stoch (Logistic)
             * 4: Linden Probability
             * 5: Det (ReLu)
             * 6: Stoch (ReLu)
             * 7: Det + Stoch (ReLu)
             * 8: Det (Softplus)
             * 9: Stoch (Softplus)
             * 10: Det + Stoch (Softplus)
             * 11: Det (Softmax)
             * 12: Stoch (Softmax)
             * 13: Det + Stoch (Softmax)
             */
            constrain = new TestConstrain();
            constrain.Size = "1000";
            constrain.ItemBankName = "1000_0000.csv";
            constrain.ConstrainCsv = "IEEE_25item_10overlap.csv";
            constrain._MethodName = MethodName.hybridRBPParallelItemExposure;
            constrain.TimeOver = timeOver_1;
            constrain.SgNonUse = false;
            constrain.ParallelNumber = 1;
            constrain.ThreadNumber = 1;
            constrain.SearchType = EnumerationType.ParallelSearchType.maximumClique;
            constrain.subGraphSize = 100;
            constrain.ipInitLb = true;
            constrain.r_max = 0.054;
            constrain.omega = 1.0;
            constrain.beta = 1.0;
            constrain.penalty_ptn = 3;
            _TestConstrains.add(constrain);

        }
    }

    public static DecimalFormat df = new DecimalFormat("0000");
    public static int Loops = 1;

    public String Size;
    public String ItemBankName;
    public String ConstrainCsv;
    public int LoopIdx;
    private MethodName _MethodName;
    private double TimeOver;
    public ITestGenerator Model;

    BaseTester(int loopIdx, TestConstrain con) {
        this.LoopIdx = loopIdx;
        this.Size = con.Size;
        this.ItemBankName = con.ItemBankName;
        this.ConstrainCsv = con.ConstrainCsv;
        this.TimeOver = con.TimeOver;
        this._MethodName = con._MethodName;

        //対象のGeneratorをメソッド名から判別
        switch (con._MethodName) {
            case hybridRBPParallel:
                this.Model = new HybridRBPParallel(con.ParallelNumber, con.ThreadNumber, null, con.SearchType, con.SgNonUse, con.subGraphSize, con.ipInitLb);
                break;
            case hybridRBPParallelItemExposure:
                this.Model = new HybridRBPParallelItemExposure(con.ParallelNumber, con.ThreadNumber, null, con.SearchType, con.SgNonUse, con.subGraphSize, con.ipInitLb, con.r_max, con.omega, con.beta, con.penalty_ptn);
                break;
            case hybridRBP:
                this.Model = new HybridRBP();
                break;
            case rndmcp:
                this.Model = new RndMCP();
                break;
            default:
                break;
        }
    }

    public void run() {
        //Generatorの初期設定
        this.SetInitializeSetting();

        //テスト生成
        this.Model.Generate();

        //結果出力
        this.OutputResult();
    }

    //Generatorの初期設定
    private void SetInitializeSetting() {
        //探索時間を設定
        this.Model.SetExecuteTime(this.TimeOver);

        //ファイル名の設定
        //String filename = ".//ItemDB//" + df.format(Integer.parseInt(this.Size)) + "_" + this.df.format(this.LoopIdx) + ".csv";
        String filename = ".//ItemDB//" + this.ItemBankName;

        //アイテムバンクが存在しない場合にシミュレーションデータを作成するメソッド
        UtiltyFunction.CreateItemDataBase(filename, Integer.parseInt(this.Size));

        //テスト構成条件を読み込み
        Constraint con = Reader.ConstraintRead(".//Constraint//" + this.ConstrainCsv);

        //アイテムバンクを読み込み
        ArrayList<Item> itmeDb = Reader.itemDBRead(filename);

        /*
        ArrayList<ArrayList<Double>> info_3pl = new ArrayList<>();
        for (double th : con.theta) {
            ArrayList<Double> pl3 = new ArrayList<>();
            for (Item itm : itmeDb) {
                pl3.add(Double.valueOf(itm.getInfo(th)));
            }
            info_3pl.add(pl3);
        }

        for (ArrayList<Double> th : info_3pl) {
            SynchronizedSummaryStatistics stats = new SynchronizedSummaryStatistics();
            for (Double score : th) {
                stats.addValue(score);
            }
            Double mean = stats.getMean();
            Double stdev = stats.getStandardDeviation();
            System.out.println(mean);
            System.out.println(stdev);
        }
         */

        //Constraintにアイテムバンクをセット
        con.setItemBank(itmeDb);

        //ModelのConstraintを設定
        this.Model.SetConstraint(con);

        //モデルにログのインスタンスを設定
        this.SetLogger();
    }

    //ログの設定
    private void SetLogger() {
        PrintWriter log = null;
        try {
            log = new PrintWriter(".//log//" + df.format(Integer.parseInt(this.Size)) +
                    "_" + df.format(this.LoopIdx) + this._MethodName + this.ConstrainCsv + ".log");
        } catch (Exception e) {
            e.printStackTrace();
        }

        this.Model.SetLogger(log);
    }

    //結果出力メソッド
    private void OutputResult() {
        //最大クリークの大きさを出力
        this.Model.PrintResultSize();
        //生成したテストをCsv出力
        String path = df.format(Integer.parseInt(this.Size)) + "_" + this.df.format(this.LoopIdx) + "_" + this.ConstrainCsv;
        //テスト結果を出力
        this.Model.OutputResult(path);
    }

    public static void main(String[] args) {
        int times = 1;
        //テスト構成条件の数だけ実行する。
        for (TestConstrain testConstrain : TestConstrains._TestConstrains) {
            for (int idx = 0; idx < Loops; idx++) {
                BaseTester test = new BaseTester(idx, testConstrain);
                test.start();
                //最高3個まで、並列実行する。
                System.out.println(times);
                if (times % 4 == 0) {
                    try {
                        //実行時間分待つ
                        Thread.sleep((long)testConstrain.TimeOver);
                        //Thread.sleep((long)1000.0 * 5);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
                //並列実行しない場合は以下の呼び出しを行う。
                //test.run();
            }
            times++;
        }
    }
}
