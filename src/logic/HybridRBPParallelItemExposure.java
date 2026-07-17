package logic;

import basis.BaseTestHybridRBPGenerator;
import basis.EnumerationType;
import lib.MTRandom;
import util.UtiltyFunction;
import util.score.ExposureCounter;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.Random;

public class HybridRBPParallelItemExposure extends BaseTestHybridRBPGenerator {

    private double r_max;
    private double omega;
    private double beta;
    private int penalty_ptn;

    public HybridRBPParallelItemExposure(int parallelNumber, int threadNumber, ArrayList<BitSet> initClique,
                                         EnumerationType.ParallelSearchType searchType, boolean sgNonUse, int subGraphSize,
                                         boolean ipLbInit, double r_max, double omega, double beta, int penalty_ptn) {
        super.method = EnumerationType.MethodName.hybridRBPParallel;
        this.ParallelNumber = parallelNumber;
        this.ThreadNumber = threadNumber;
        super.CurrentClique = initClique;
        this.SearchType = searchType;
        this.SgNonUse = sgNonUse;
        this.subGraphSize = subGraphSize;
        this.ipLbInit = ipLbInit;
        this.r_max = r_max;
        this.omega = omega;
        this.beta = beta;
        this.penalty_ptn = penalty_ptn;
    }

    private long start;
    private double logspan;
    private long befLogTime;

    public int ParallelNumber;
    public int ThreadNumber;
    public EnumerationType.ParallelSearchType SearchType;

    public boolean SgNonUse;
    public int subGraphSize;
    public boolean ipLbInit;

    private boolean first_ip;
    public double[] ItemExposures;
    public HashMap<Integer, HashMap<String, Number>> eliminate;

    @Override
    public void Generate() {
        System.out.println("サブグラフサイズ：" + String.valueOf(this.subGraphSize));
        System.out.println("整数計画法の下限値利用：" + String.valueOf(this.ipLbInit));
        System.out.println("並列化数：" + String.valueOf(this.ParallelNumber));
        System.out.println("項目重複数条件：" + super.constraint.UBofOverlappingItems.get(0).toString());

        super.subGraphSize = this.subGraphSize;
        super.ipLbInit = this.ipLbInit;
        super.ParallelNum = this.ParallelNumber;
        super.AlreadyInitSearch = true;
        this.first_ip = false;
        this.eliminate = new HashMap<>();
        String high = this.SgNonUse ? "" : "H";

        //super.ReadTests("");

        super.CurrentClique = new ArrayList<>();
        super.result = new ArrayList<>();
        this.ItemExposures = new double[this.constraint.getItemBank().size()];

        if (!super.InitializeCheck()) {
            return;
        }

        start = System.currentTimeMillis();
        logspan = 1000.0 * 60 * 10;
        befLogTime = System.currentTimeMillis();

        super._C1 = 100000;
        super._C2 = 1000.0 * 60 * 60 * 3;
        super._timeOver = 1000.0 * 60 * 60 * 6;

        if (super.AlreadyInitSearch) {
            super.ExportCsv(0, 0, 0, System.currentTimeMillis() - ((long)super._timeOver));
        } else {
            super.ExportCsv(0, 0, 0, System.currentTimeMillis());
        }

        super.InitialSearch();

        super.ExportCsv(0, 0, super.CurrentClique.size(), System.currentTimeMillis());

        /* hybridMCP */
        int add = 0;

        do {
            //頂点追加プロセス
            this.add();
            //探索中のクリークが最大クリークよりも大きい場合は交換
            if (super.result.size() < super.CurrentClique.size()) {
                super.result = (ArrayList<BitSet>) super.CurrentClique.clone();
            }
            /* hybridMCP */
            if (this.SgNonUse) {
                add++;
            }
            /* hybridMCP */
            if (this.SgNonUse && 1000 <= add) {
                this.remove();
                add = 0;
            }
        } while (super.timeOver > System.currentTimeMillis() - start);

        if (super.Log != null) {
            super.Log.close();
        }

        //探索中のクリークが最大クリークよりも大きい場合は交換
        if (super.result.size() < super.CurrentClique.size()) {
            super.result = (ArrayList<BitSet>) super.CurrentClique.clone();
        }

        super.ExportLstCsv(this.ParallelNumber);
    }

    private void add() {

        boolean slv = true;
        do {

            ArrayList<BitSet> tmpV = new ArrayList<>();
            do {
                ArrayList<BitSet> e;

                // todo: 後で整理
                if (this.SearchType == EnumerationType.ParallelSearchType.maximumClique) {
                    //MultiThreadSolver a = new MultiThreadSolver();
                    MultiThreadSolverItemExposure a = new MultiThreadSolverItemExposure();
                    a.setConstraint(super.constraint);
                    a.st = this.start;
                    a.limit = this.timeOver;
                    a.threadNum = this.ThreadNumber;
                    a.SgNonUse = this.SgNonUse;
                    a.subGraphSize = this.subGraphSize;
                    a.ipLbInit = this.ipLbInit;
                    a.first = this.first_ip;
                    a.ItemExposures = this.ItemExposures;
                    a.eliminate = this.eliminate;
                    a.penalty_ptn = this.penalty_ptn;

                    boolean output;
                    if (System.currentTimeMillis() - befLogTime > logspan) {
                        output = true;
                        befLogTime = System.currentTimeMillis();
                    } else {
                        output = false;
                    }

                    if ((e = a.assemble(super.CurrentClique, output, this.ParallelNumber, this.r_max, this.omega, this.beta)) != null) {
                        this.first_ip = false;
                        //探索結果をテンポラリに保存
                        tmpV.addAll(e);
                        //追加した頂点数の総数を更新
                        super.LpTotalVertices += tmpV.size();
                        //Lpで発見した解の総数を更新
                        super.LpTotalSolutions += a.TotalSolutions;
                        //探索結果をCSV出力
                        super.ExportCsv(a.TotalSolutions, tmpV.size(), super.CurrentClique.size(), System.currentTimeMillis());
                        //適格確率を継承
                        this.eliminate = a.eliminate;
                    } else {
                        slv = false;
                        //探索結果をCSV出力
                        super.ExportCsv(0, 0, super.CurrentClique.size(), System.currentTimeMillis());
                    }
                    System.gc();
                }

            } while (tmpV.size() < 1 && slv);

            if (slv) {
                //探索結果の最大クリークを探索中のクリークに追加
                super.CurrentClique.addAll(tmpV);
                System.out.print("|");
                System.out.print("size:" + super.CurrentClique.size());
                for (BitSet ts : tmpV) {
                    int index = ts.nextSetBit(0);
                    while (0 <= index) {
                        this.ItemExposures[index] += 1;
                        index = ts.nextSetBit(index + 1);
                    }
                }
                if (super.timeOver < System.currentTimeMillis() - start) {
                    return;
                }
            } else {
                this.remove();
            }

        } while (slv && !this.SgNonUse);
        System.out.println("add done, size:" + super.CurrentClique.size());
    }

    private void remove() {
        if (super.timeOver < System.currentTimeMillis() - start) {
            return;
        }

        int rmTests = 100;
        System.out.println("remove done, size" + super.CurrentClique.size()  + "addcount");
        System.out.println("remove done, size" + rmTests + "clique");

        for (int i = 0; i < rmTests; i++) {
            Random r = new MTRandom(555);

            // クリークサイズが0以下のときは削除しない（出来ない）
            if (super.CurrentClique.size() > 0) {
                int idx = r.nextInt(super.CurrentClique.size());
                super.CurrentClique.remove(idx);
            }
        }
    }

    public void ExportCsv(int solveSize, int cliqueSize, int currentSize, long timeMillis) {

        try {
            String prefix = this.first_ip ? "first-" : "";
            String FileFullPath = ".//log//" + prefix + UtiltyFunction.GetFileName() + '_' +
                    this.constraint.getItemBank().size() + "_Penalty-" + this.penalty_ptn + '_' + this.constraint.UBofOverlappingItems.get(0).toString() + ".csv";
            // 出力ファイルの作成
            FileWriter f = new FileWriter(FileFullPath, true);
            PrintWriter p = new PrintWriter(new BufferedWriter(f));

            // 内容をセットする。
            p.print(solveSize);
            p.print(",");
            p.print(cliqueSize);
            p.print(",");
            p.print(currentSize + cliqueSize);
            p.print(",");
            if (super.result != null) {
                if (currentSize + cliqueSize < super.result.size()) {
                    p.print(super.result.size());
                } else {
                    p.print(currentSize + cliqueSize);
                }
            } else {
                p.print(0);
            }
            p.print(",");
            p.print(timeMillis);
            p.println();

            // ファイルに書き出し閉じる
            p.close();

            System.out.println("ファイル出力完了！");

        } catch (Exception ex) {
            ex.printStackTrace();
        }

    }

    @Override
    public void OutputResult(String FileName) {

        //todo:テスト条件毎にフォルダ構成を分けたい。

        String FileFullPath = this.OUTPUT_FILE_PATH + UtiltyFunction.GetFileName() + method + "-Penalty" + "_" + String.valueOf(this.penalty_ptn) + "_" + FileName;
        PrintWriter pt = null;
        try {
            pt = new PrintWriter(FileFullPath);
        } catch (Exception e) {
            e.printStackTrace();
            return;
        }
        pt.println("版構成条件概要");
        pt.println("アイテムバンクサイズ," + this.constraint.getItemBank().size());

        pt.println("分野,出題数,重複項目数,サブグラフサイズ,初期値,並列化数");

        for (int i = 0; i < this.constraint.Fields.size(); i++) {
            pt.println(this.constraint.Fields.get(i) + "," + this.constraint.NumOfItems.get(i) + "," +
                    this.constraint.UBofOverlappingItems.get(i) + "," + String.valueOf(this.subGraphSize) + "," +
                    String.valueOf(this.ipLbInit) + "," + String.valueOf(this.ParallelNum));
        }
        pt.println("theta,LB of I(theta), UB of I(theta)");
        for (int iii = 0; iii < this.constraint.theta.size(); iii++) {
            pt.print(this.constraint.theta.get(iii) + ",");
            pt.print(this.constraint.InformationUB.get(iii) + ",");
            pt.println(this.constraint.InformationLB.get(iii));
        }


        ExposureCounter e = new ExposureCounter();
        e.SetData(this.constraint.getItemBank());
        pt.println("構成テスト数," + this.result.size());
        pt.println("露出度," + e.Score(this.result));

        pt.println("以下構成テスト");
        pt.println("-----");
        IDGen();
        for (int i = 0; i < this.result.size(); i++) {
            //System.out.println(this.result.get(i));
            pt.println(this.resultIds.get(i));
        }
        pt.println("-----");

        pt.close();

    }
}
