package logic;

import java.util.*;

import ilog.concert.*;
import ilog.cplex.IloCplex;
import util.Constraint;
import util.Item;
import util.UtiltyFunction;
import util.graph.GraphStructure;

import java.io.FileWriter;
import java.io.BufferedWriter;
import java.io.PrintWriter;

public class LpAfterClique {
    private String PATH = ".//";
    private String LPPATH = PATH + "lp//";
    private String LOG_PATH = PATH + "log//";

    private boolean debug = true;

    public static void main(String[] args) {
        RandomTestGenForExp a = new RandomTestGenForExp();
        a.FileLoader();
        BitSet hoge = a.assemble();
        System.out.println(hoge);
        System.out.println(hoge.cardinality());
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
     * 初期解に探索済のクリークを持つ場合のアセンブラ
     */
    public ArrayList<BitSet> assemble(ArrayList<BitSet> q) {
        start = System.currentTimeMillis();
        if (this.Constraint == null) {
            System.out.println("テスト条件が設定されていません");
            return null;
        } else {

            ArrayList<BitSet> result = null;
            ArrayList<BitSet> solutions = null;

            try {
                Thread.sleep(700);
            } catch (Exception e) {
                e.printStackTrace();
            }

            //解を分割して取得出来るようにしている。
            //今は1回しか取得しない。
            for (int i = 0; i < 1; i++) {
                ArrayList<BitSet> ret = this.Solve(q);
                System.gc();
                System.runFinalization();
                if (ret != null) {
                    if (solutions == null) {
                        solutions = new ArrayList<>();
                    }
                    solutions.addAll(ret);
                }
            }


            //追加可能なテストが発見出来た場合
            if (solutions != null) {
                //クリークに追加可能なテストから最大クリークを探索する。
                result = this.SearchMaxClique(solutions);
                //解サイズとクリークサイズの関係をCSVに出力
                this.ExportCsv(solutions.size(), result.size(), q.size());

                System.gc();
                System.runFinalization();
            }

            return result;
        }

    }

    /**
     * 整数計画法を用いて、実行可能テストをリスト形式で返却
     */
    public ArrayList<BitSet> Solve(ArrayList<BitSet> clique) {
        String times = UtiltyFunction.GetFileName();
        ArrayList<BitSet> result = null;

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

            cplex.use(new LogCallback(numVars, -1, 1));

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


            //todo:取得した最大クリーク同士を接続する。
            //todo:探索parameterの調整

            //解のプールサイズの上限を拡張
            //todo:poolサイズの調整
            //cplex.setParam(IloCplex.Param.MIP.Limits.Populate, 50);

            cplex.setParam(IloCplex.Param.MIP.Pool.Replace, 2);

            if (cplex.populate()) {
//            if (cplex.solve()) {
                if (this.debug) {
                    System.out.println(cplex.getStatus());
                }

                result = new ArrayList<>();

                //解プールのノード数を取得
                int poolSize = cplex.getSolnPoolNsolns();

                for (int i = 0; i < poolSize; i++) {
                    //アイテムバンクの使用可否BitSet
                    BitSet usedItem = new BitSet();

                    //解プールからテスト構成を取り出す
                    double[] solution = cplex.getValues(numVars, i);

                    for (int l = 0; l < solution.length; l++) {
                        //todo:不要な分岐と思うけど消していない。（引き継ぎ時点であった。）
                        if (l < itemBankSize) {
                            //Binary変数を利用していても1.0にならないケースがあるため、この条件式。
                            if (solution[l] > 0.9) {
                                usedItem.set(l);

                                //ItemBankの出現数を加算：現在は不要
                                this.ItemDB.get(l).cnt++;

                            } else if (solution[l] < 0.1) {
                                usedItem.clear(l);
                            }
                        }
                    }

                    result.add(usedItem);
                }
            }


            //cplexをclose
            cplex.end();

            cplex = null;

            return result;
        } catch (IloException exc) {
            System.err.println("Concert exception caught: " + exc);
            return null;
        }

    }

    private ArrayList<BitSet> SearchMaxClique(ArrayList<BitSet> graph) {
        BitSet[] subGraph = this.SubGraph(graph);

        GraphStructure g = new GraphStructure();
        g.SetAdjMatrix(subGraph);

        System.out.println("MCP_start");
        MaxClique MC = new MaxClique();
        //todo:クリーク探索の時間が定数
        String state = MC.Solve(g, 1000.0 * 60 * 10);
        System.out.println("MCP_Done");

        ArrayList<BitSet> maxClique = new ArrayList<>();

        if (0 < MC.Qmax.size()) {
            Iterator<Integer> it = MC.Qmax.iterator();

            while (it.hasNext()) {
                int index = it.next();
                BitSet useItem = (BitSet) graph.get(index).clone();
                maxClique.add(useItem);
            }
        } else {
            //todo:クリークが見つからない場合はランダムに1つ追加する。
            //todo:現状はindex=0
            maxClique.add(graph.get(0));
        }
        System.out.println("maxCliqueSize" + maxClique.size());

        return maxClique;
    }

    private BitSet[] SubGraph(ArrayList<BitSet> SubGraphV) {
        System.out.println("-----CreateSubGraph-----");
        BitSet[] SubGAdjMatrix = new BitSet[SubGraphV.size()];

        for (int i = 0; i < SubGraphV.size(); i++) {
            SubGAdjMatrix[i] = new BitSet();
            BitSet testi = (BitSet) SubGraphV.get(i).clone();
            for (int j = 0; j < SubGraphV.size(); j++) {
                if (j < i) {
                    boolean b = SubGAdjMatrix[j].get(i);
                    SubGAdjMatrix[i].set(j, b);
                } else if (j == i) {
                    SubGAdjMatrix[i].clear(j);
                } else if (j > i) {
                    BitSet testj = (BitSet) SubGraphV.get(j).clone();
                    testj.and(testi);
                    SubGAdjMatrix[i].set(j, this.Constraint.overlapCheck(testj));
                }
            }
        }
        System.out.println("-----DoneSubGraph");

        return SubGAdjMatrix;
    }

    public void ExportCsv(int solveSize, int cliqueSize, int currentSize) {

        //todo:制約条件毎にファイルを分けたい。
        String dbPath = GetPathFormat(String.valueOf(this.ItemDB.size()));
        String testPath = GetPathFormat(String.valueOf(this.Constraint.NumOfItems.get(0)));
        String duplicatePath = GetPathFormat(String.valueOf(this.Constraint.UBofOverlappingItems.get(0)));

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

    public String GetPathFormat(String s) {
        return s + "//";
    }

    public class LogCallback extends IloCplex.MIPInfoCallback {
        IloNumVar[] _var;
        long        _lastLog;
        double      _lastIncumbent;

        LogCallback(IloNumVar[] var, int lastLog, double lastIncumbent) {
            _var = var;
            _lastLog = lastLog;
            _lastIncumbent = lastIncumbent;
        }

        public void main() throws IloException {

        }
    }
}