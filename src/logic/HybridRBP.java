package logic;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Random;

import basis.BaseTestHybridRBPGenerator;
import lib.MTRandom;
import basis.EnumerationType;

public class HybridRBP extends BaseTestHybridRBPGenerator {

    public HybridRBP() {
        super.method = EnumerationType.MethodName.hybridRBP;
    }

    private long start;
    private double logspan;
    private long befLogTime;

    @Override
    public void Generate() {
        //初期探索解を持つ
        //todo:外側から設定出来るようにする。
        super.AlreadyInitSearch = true;

        //外部ファイルから初期解のテストを読み込み
        super.ReadTests("");

        //共通チェック処理
        if (!super.InitializeCheck()) {
            return;
        }

        start = System.currentTimeMillis();
        logspan = 1000.0 * 60 * 10;
        befLogTime = System.currentTimeMillis();

        //todo:初期解の構成条件をTester側で指定させる。
        super._C1 = 100000;
        super._C2 = 1000.0 * 60 * 60 * 3;
        super._timeOver = 1000.0 * 60 * 60 * 6;

        //初期解をRndMCP法で探索
        super.InitialSearch();

        do {
            this.add();
            this.remove();
        } while (super.timeOver > System.currentTimeMillis() - start);
        if (super.Log != null) {
            super.Log.close();
        }
        super.result = this.CurrentClique;
    }

    private int AddsCount = 0;

    private int poolsize = 1;

    private void add() {

        boolean slv = true;
        int c = 0;
        AddsCount = 0;
        do {

            ArrayList<BitSet> tmpV = new ArrayList<>();
            do {
                BitSet e;
                RandomTestGenForExp a = new RandomTestGenForExp();
                a.setConstraint(super.constraint);

                if ((e = a.assemble(CurrentClique)) != null) {
                    tmpV.add(e);
                } else {
                    slv = false;
                }
                System.gc();
            } while (tmpV.size() < poolsize && slv);
            if (slv) {
                this.CurrentClique.addAll(tmpV);
                AddsCount += tmpV.size();
                System.out.print("|");
                System.out.print("size:" + super.CurrentClique.size());
                c++;
                if (c % 50 == 0) {
                    System.out.println();
                }
                if (c > 100) {
                    break;
                }
                if (super.timeOver < System.currentTimeMillis() - start) {
                    return;
                }
            }

        } while (slv);
        System.out.println("add done, size:" + super.CurrentClique.size());
    }

    private void remove() {
        if (super.timeOver < System.currentTimeMillis() - start) {
            return;
        }

        int rmTests = 100;
        System.out.println("remove done, size" + super.CurrentClique.size()  + "addcount");
        System.out.println("remove done, size" + rmTests + "clique");

        if (rmTests == 0) {
            rmTests = 1;
        }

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
