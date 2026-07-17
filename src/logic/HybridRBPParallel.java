package logic;

import basis.BaseTestHybridRBPGenerator;
import basis.EnumerationType;
import lib.MTRandom;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Random;

public class HybridRBPParallel extends BaseTestHybridRBPGenerator {

    public HybridRBPParallel(int parallelNumber, int threadNumber, ArrayList<BitSet> initClique,
                             EnumerationType.ParallelSearchType searchType, boolean sgNonUse, int subGraphSize,
                             boolean ipLbInit) {
        super.method = EnumerationType.MethodName.hybridRBPParallel;
        this.ParallelNumber = parallelNumber;
        this.ThreadNumber = threadNumber;
        super.CurrentClique = initClique;
        this.SearchType = searchType;
        this.SgNonUse = sgNonUse;
        this.subGraphSize = subGraphSize;
        this.ipLbInit = ipLbInit;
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
        String high = this.SgNonUse ? "" : "H";

        //super.ReadTests("");

        super.CurrentClique = new ArrayList<>();
        super.result = new ArrayList<>();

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
/* hybridMCP *//*

            if (this.SgNonUse) {
                add++;
            }
            */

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
                    MultiThreadSolver a = new MultiThreadSolver();
                    a.setConstraint(super.constraint);
                    a.st = this.start;
                    a.limit = this.timeOver;
                    a.threadNum = this.ThreadNumber;
                    a.SgNonUse = this.SgNonUse;
                    a.subGraphSize = this.subGraphSize;
                    a.ipLbInit = this.ipLbInit;

                    boolean output;
                    if (System.currentTimeMillis() - befLogTime > logspan) {
                        output = true;
                        befLogTime = System.currentTimeMillis();
                    } else {
                        output = false;
                    }

                    if ((e = a.assemble(super.CurrentClique, output, this.ParallelNumber)) != null) {
                        //探索結果をテンポラリに保存
                        tmpV.addAll(e);
                        //追加した頂点数の総数を更新
                        super.LpTotalVertices += tmpV.size();
                        //Lpで発見した解の総数を更新
                        super.LpTotalSolutions += a.TotalSolutions;
                        //探索結果をCSV出力
                        super.ExportCsv(a.TotalSolutions, tmpV.size(), super.CurrentClique.size(), System.currentTimeMillis());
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
}
