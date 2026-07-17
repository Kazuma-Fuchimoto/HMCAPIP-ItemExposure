package logic;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Random;

import ilog.concert.*;
import ilog.cplex.IloCplex;
import util.Constraint;
import util.Item;
import util.Reader;
import util.UtiltyFunction;

public class RandomTestGenForExp {
    //This class assemble random test forms using CPLEX.
    //This class is like Belov 2008,PSYCHOMETRIKA.

    private String PATH = ".//";

    private String ITEMDBPATH = PATH + "ItemDB//sample1000.csv";
    private String LPPATH = PATH + "lp//";
    private String LOG_PATH = PATH + "log//";
    private String CONSTRAINTPATH = PATH + "sample.csv";

    private boolean debug = true;

    public static void main(String[] args) {
        RandomTestGenForExp a = new RandomTestGenForExp();
        a.FileLoader();
        BitSet hoge = a.assemble();
        System.out.println(hoge);
        System.out.println(hoge.cardinality());
    }

    public void FileLoader() {
        ItemDB = Reader.itemDBRead(ITEMDBPATH);
        Constraint = Reader.ConstraintRead(CONSTRAINTPATH);
    }

    private int itemBankSize;
    private ArrayList<Item> ItemDB = new ArrayList<>();
    public void setConstraint(Constraint con) {
        Constraint = con;
        ItemDB = Constraint.getItemBank();
    }

    private Random RANDOM = new Random();
    private Constraint Constraint = null;

    long start;

    /**
     * 初期解がnullの場合のアセンブラ
     */
    public BitSet assemble() {
        return this.assemble(new ArrayList<>());
    }

    /**
     * 初期解に探索済のクリークを持つ場合のアセンブラ
     */
    public BitSet assemble(ArrayList<BitSet> q) {
        start = System.currentTimeMillis();
        if (this.Constraint == null) {
            System.out.println("テスト条件が設定されていません");
            return null;
        } else {
            try {
                Thread.sleep(700);
            } catch (Exception e) {
                e.printStackTrace();
            }
            ExportCsv(1, 1, q.size());
            return this.Solve(q);
        }
    }

    public BitSet Solve(ArrayList<BitSet> clique) {
        //this method make LP model file for CPLEX.
        //return the filename made.

        String times = UtiltyFunction.GetFileName();
        BitSet result = null;

        try {
            IloCplex cplex = new IloCplex();

            this.itemBankSize = ItemDB.size();
            int constSize = this.Constraint.theta.size();

            IloNumVar[] numVars = new IloNumVar[this.itemBankSize];
            IloNumExpr[][] infoNumExprs = new IloNumExpr[constSize][this.itemBankSize];
            double[] randoms = new double[this.itemBankSize];

            for (int i = 0; i < itemBankSize; i++) {

                //テスト項目を取得
                Item item = this.ItemDB.get(i);

                //テスト項目の有無をバイナリ変数化
                numVars[i] = cplex.boolVar(item.id);

                //重み付けをサンプリング
                randoms[i] = RANDOM.nextDouble();

                //制約条件を保持
                for (int j = 0; j < constSize; j++) {
                    infoNumExprs[j][i] = cplex.prod(item.getInfo(this.Constraint.theta.get(j)), numVars[i]);
                }
            }

            System.out.print("cliqueSize" + clique.size());
            for (int p = 0; p < clique.size(); p++) {
                System.out.println(clique.get(p));
            }

            if (clique.size() != 0) {
                for (BitSet test : clique) {
                    IloNumVar[] itemVars = new IloNumVar[this.Constraint.NumOfItems.get(0)];
                    int idx = 0;

                    if (clique.size() == 12) {
                        System.out.print("");
                    }

                    for (int i = 0; i < test.length(); i++) {
                        if (test.get(i)) {
                            itemVars[idx] = numVars[i];
                            idx++;
                        }
                    }
                    //テスト毎に重複項目数の条件を追加する。
                    cplex.addLe(cplex.sum(itemVars), this.Constraint.UBofOverlappingItems.get(0));
                }
            }

            //todo:制約条件の追加（情報量の制約条件）
            //todo:制約条件の追加（重複項目数の制約条件）

            //目的関数のインスタンス
            IloLinearNumExpr objective = cplex.linearNumExpr();

            //目的関数を設定
            objective.addTerms(randoms, numVars);

            //目的関数の条件を指定して追加
            cplex.addMaximize(objective);

            //制約条件：テスト項目数
            //todo:テスト数が定数になっている。
            cplex.addEq(cplex.sum(numVars), this.Constraint.NumOfItems.get(0));

            //制約条件：テスト情報量
            for (int k = 0; k < constSize; k++) {
                cplex.addRange(this.Constraint.InformationLB.get(k), cplex.sum(infoNumExprs[k]), this.Constraint.InformationUB.get(k));
            }

            if (this.debug) {
                //Debug時はlpファイルを出力
                //cplex.exportModel(this.LPPATH + times + ".java.lp");
            }

            //todo:整数計画法で実行可能解を取得する。
            //todo:取得した実行可能解から最大クリークを探索する。
            //todo:取得した最大クリーク同士を接続する。
            //todo:探索parameterの調整

            if (cplex.solve()) {
                if (this.debug) {
                    System.out.println(cplex.getStatus());
                }

                result = new BitSet();

                double[] solution = cplex.getValues(numVars);

                String tmp = "";
                for (int l = 0; l < solution.length; l++) {
                    if (l < itemBankSize) {
                        if (solution[l] > 0.9) {
                            result.set(l);
                            tmp = tmp + ItemDB.get(l).id.substring(5) + ",";

                            //ItemBankの出現数を加算
                            //todo:ItemDbの出現数を保存
                            //todo:現状は利用していないので、コメントアウト
                            //this.ItemDB.get(l).cnt++;

                        } else if (solution[l] < 0.1) {
                            result.clear(l);
                        }
                    } else {
                        tmp = tmp + solution[l] + ",";
                    }
                }
            }

            //cplexをclose
            cplex.end();

            return result;
        } catch (IloException exc) {
            System.err.println("Concert exception caught: " + exc);
            return null;
        }

    }

    public void ExportCsv(int solveSize, int cliqueSize, int currentSize) {

        try {
            // 出力ファイルの作成
            FileWriter f = new FileWriter(LOG_PATH + "clique.csv", true);
            PrintWriter p = new PrintWriter(new BufferedWriter(f));

            // 内容をセットする。
            p.print(solveSize);
            p.print(",");
            p.print(cliqueSize);
            p.print(",");
            p.print(currentSize + cliqueSize);
            p.print(",");
            p.print(System.currentTimeMillis());
            p.println();

            // ファイルに書き出し閉じる
            p.close();

            System.out.println("ファイル出力完了！");

        } catch (Exception ex) {
            ex.printStackTrace();
        }

    }

}
