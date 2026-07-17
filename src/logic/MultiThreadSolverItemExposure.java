package logic;

import util.Constraint;
import util.Item;
import util.UtiltyFunction;
import util.graph.GraphStructure;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.lang.InterruptedException;

public class MultiThreadSolverItemExposure {
    private String PATH = ".//";
    private String LOG_PATH = PATH + "log//";

    private boolean debug = true;
    public boolean first;

    private ArrayList<Item> ItemDB = new ArrayList<>();

    public void setConstraint(Constraint con) {
        this.Constraint = con;
        this.ItemDB = Constraint.getItemBank();
    }

    private Constraint Constraint = null;

    long start;

    public long st;
    public double limit;

    public int TotalSolutions = 0;
    private boolean FullEdge;

    public int threadNum;

    public boolean subgraphBool;
    public boolean SgNonUse;
    public int subGraphSize;
    public boolean ipLbInit;
    public double[] ItemExposures;
    public HashMap<Integer, HashMap<String, Number>> eliminate;

    public int penalty_ptn;

    /**
     * 初期解に探索済のクリークを持つ場合のアセンブラ
     */
    public ArrayList<BitSet> assemble(ArrayList<BitSet> clique, boolean output, int parallelNum, double r_max, double omega, double beta) {
        start = System.currentTimeMillis();
        if (this.Constraint == null) {
            System.out.println("テスト条件が設定されていません");
            return null;
        } else {

            ArrayList<BitSet> result = null;
            ArrayList<BitSet> solutions = null;

            //基底となるモデルを生成する。
            LpModelItemExposure baseModel = new LpModelItemExposure();
            //LpModelItemBST baseModel = new LpModelItemBST();
            //モデルの基本情報を設定
            baseModel.setConstraint(this.Constraint);
            //サブグラフの重複条件を入れるかどうか
            baseModel.subGraphFlag = this.subgraphBool;
            //項目露出数条件
            baseModel.ItemExposures = this.ItemExposures;


            //整数計画法のモデルの制約条件を設定
            //todo:モデルの制約条件は共通なので、処理を統一したい
            //todo:ソルバーの加減で工夫しないとできなさそう。
//            baseModel.CreateConstraints(clique);

            boolean endFlg = false;

            ArrayList<Long> nodeTotal = new ArrayList<>();
            ArrayList<Integer> cutTotal = new ArrayList<>();
            ArrayList<Long> calTime = new ArrayList<>();
            ArrayList<Long> oh = new ArrayList<>();
            long mcTime = 0;

            int sub_graph_size = this.first ? 100000 : this.subGraphSize;
            //int sub_graph_size = this.subGraphSize;
            if (this.first) {
                this.eliminate = new HashMap<>();
                for (int i = 0; i < this.ItemDB.size(); i++) {
                    HashMap<String, Number> eliminate_i = new HashMap<>();
                    eliminate_i.put("alpha", 0);
                    eliminate_i.put("epsilon", 0);
                    this.eliminate.put(i, eliminate_i);
                }
            }

            //int sub_graph_size = this.first ? 1 : this.subGraphSize;
            System.out.println("");
            System.out.println("graph size: " + sub_graph_size);

            do {
                //スレッド管理サービス
                final ExecutorService executor = Executors.newCachedThreadPool();
                //スレッドを投げたクラスのCallメソッドを呼び出し、その戻り値を格納するリスト
                ArrayList<Future<IPResultModel>> list = new ArrayList<>();

                //todo:整数計画法をマルチスレッドで解く
                //todo:マルチスレッドの数はコンストラクタで設定する。
                if (this.first) {
                    parallelNum = 1;
                    if (10 <= parallelNum * this.threadNum) {
                        this.threadNum = 10;
                    }
                }

                for (int i = 0; i < parallelNum; i++) {
                    //LpSearch solver = new LpSearch();
                    LpSearchMulti solver = new LpSearchMulti();

                    int graphSize = this.first ? (solutions != null ? solutions.size() : 0) : clique.size();

                    solver.Cplex = baseModel.GetModeler(clique, solutions, this.ipLbInit, graphSize, this.eliminate, r_max, omega, beta, this.penalty_ptn);
                    solver.NumVars = baseModel.NumVars;
                    solver.itemBankSize = this.ItemDB.size();
                    solver.threadNum = this.threadNum;

                    if (first) {
                        this.eliminate = baseModel.eliminate;
                    }

                    //Executorがスレッドを投げて管理する。
                    Future<IPResultModel> future = executor.submit(solver);
                    //戻り値管理用のリストに追加する。
                    list.add(future);
                }

                executor.shutdown();
                try {
                    if (!executor.awaitTermination(60, TimeUnit.MINUTES)) {
                        // 待機がタイムアウトしたとき
                        System.out.println("一定時間待機したが終了しないタスクがあるので、実行中のタスクをキャンセルする");
                        executor.shutdownNow(); // 実行中のタスクをキャンセルする
                        // 実際に停止するまでもう一回待機
                        if (!executor.awaitTermination(60, TimeUnit.SECONDS)) {
                            // 待機がタイムアウトしたとき
                            System.out.println("実行中のタスクをキャンセルできない");
                        }
                        System.out.println(executor.isTerminated());
                        break;
                    }
                } catch (Exception e) {
                    // 現在のスレッドが割り込みされたとき、実行中のタスクを（もう一度）キャンセルしておく
                    executor.shutdownNow();
                    // interruptedのステータスを保持
                    Thread.currentThread().interrupt();
                    break;
                }

                //探索が終了した順番に解を取り出す。
                for (Future<IPResultModel> future : list) {
                    try {
                        //探索解を取得
                        IPResultModel ret = future.get();

                        //探索解が見つかった場合は全て追加
                        if (ret.results != null && 0 < ret.results.size()) {
                            //最初に終了したスレッドの場合はインスタンスを初期化
                            if (solutions == null) {
                                solutions = new ArrayList<>();
                            }
                            //探索結果は全て追加
                            solutions.addAll(ret.results);

                            //ノード数を加算
                            nodeTotal.add(ret.nodes);
                            //カット数を加算
                            cutTotal.add(ret.cuts);

                            oh.add(ret.oh);

                            //計算時間を加算
                            calTime.add(ret.ct);

                            for (BitSet ts : ret.results) {
                                int index = ts.nextSetBit(0);
                                while (0 <= index) {
                                    this.ItemExposures[index] += 1;
                                    if (this.penalty_ptn == 4) {
                                        HashMap<String, Number> eliminateEntry = this.eliminate.get(index);
                                        eliminateEntry.put("alpha", eliminateEntry.get("alpha").doubleValue() + 1);
                                    }
                                    index = ts.nextSetBit(index + 1);
                                }
                            }
                        } else {
                            //探索解が見つからない場合は処理を抜ける。
                            executor.shutdownNow();
                            endFlg = true;
                            break;
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }

                //JVMを正常終了するために必ず呼ぶ
                executor.shutdown();

                //終了フラグが立っている場合、処理を抜ける。
                if (endFlg) {
                    break;
                }

                //制限時間に達していた場合、最大クリーク抽出アルゴリズムへ進む（10分は最大クリーク抽出の実行時間制限
                if (this.limit < (System.currentTimeMillis() - this.st - 1000.0 * 60 * 3)) {
                    break;
                }
            } while (solutions != null && solutions.size() < sub_graph_size);

             if (!first) {
                this.eliminate = baseModel.eliminate;
            }

            //追加可能なテストが発見出来た場合
            if (solutions != null && 0 < solutions.size()) {
                //発見した探索解の個数を記録する。
                this.TotalSolutions += solutions.size();

                long t = System.currentTimeMillis();
                //クリークに追加可能なテストから最大クリークを探索する。
                result = this.SearchMaxClique(solutions);
                mcTime = System.currentTimeMillis() - t;
                //解サイズとクリークサイズの関係をCSVに出力
                if (output) {
                    //todo:毎回ログに吐き出そうとすると、スレッドが溢れてエラーを引き起こすため、コメントアウト
                    //todo:一定時間でログに出力するように外側から制御中
                    //this.ExportCsv(solutions.size(), result.size(), clique.size());
                }
                this.ExportCsv(nodeTotal, cutTotal, calTime, oh, mcTime, parallelNum);
            } else {
                System.out.println("解が見つかりませんでした。");
            }

            return result;
        }
    }

    private ArrayList<BitSet> SearchMaxClique(ArrayList<BitSet> graph) {
        BitSet[] subGraph = this.SubGraph(graph);
        if (this.FullEdge) {
            return graph;
        }

        GraphStructure g = new GraphStructure();
        g.SetAdjMatrix(subGraph);

        System.out.println("MCP_start");
        MaxClique MC = new MaxClique();
        double search_time = 0.0;
        //todo:クリーク探索の時間が定数
        if (10000 < graph.size()) {
            search_time = 1000.0 * 60 * 60 * 3;
        } else {
            search_time = 1000.0 * 60 * 3;
        }
        String state = MC.Solve(g, search_time);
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

        boolean fullEdge = true;

        /*
        String prefix = this.first ? "first-" : "";
        String FileFullPath = ".//log//" + prefix + UtiltyFunction.GetFileName() + '_' +
                this.Constraint.getItemBank().size() + "_Penalty-" + this.penalty_ptn + '_' + this.Constraint.UBofOverlappingItems.get(0).toString() + ".csv";
        PrintWriter pt = null;
        try {
            pt = new PrintWriter(FileFullPath);
        } catch (Exception e) {
            e.printStackTrace();
            return SubGAdjMatrix;
        }
         */

        double noEdges = 0;
        double noAdj = 0;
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
//                    System.out.println(testj.cardinality());

                    boolean hasEdge = this.Constraint.overlapCheck(testj);
//                    System.out.println(hasEdge);
                    SubGAdjMatrix[i].set(j, hasEdge);
                    if (!hasEdge) {
                        fullEdge = false;
                    } else {
                        noEdges++;
                    }
                    noAdj++;
                }
            }
        }

        /*
        double degree = noEdges / (100 * (100 - 1) / 2);
        pt.println("隣接数,エッジ数,グラフ密度");
        pt.println((int)noAdj + "," + (int)noEdges + "," + degree);
        pt.close();
         */

        System.out.println("-----DoneSubGraph");
        this.FullEdge = fullEdge;

        return SubGAdjMatrix;
    }

    public void ExportCsv(ArrayList<Long> _nodes, ArrayList<Integer> _cuts, ArrayList<Long> _ct, ArrayList<Long> _oh, long _mcTime, int _parallelNum) {

        //todo:制約条件毎にファイルを分けたい。
        String fn = this.Constraint.getItemBank().size() + "_OC" + this.Constraint.UBofOverlappingItems +
                "_GraphSize" + String.valueOf(this.subGraphSize) + "_LB" + String.valueOf(this.ipLbInit) +
                "_Parallel" + String.valueOf(_parallelNum) + "_with_cuts_penalty_ptn-" + String.valueOf(this.penalty_ptn);

        try {
            // 出力ファイルの作成
            FileWriter f = new FileWriter(LOG_PATH + fn + "_sub.csv", true);
            PrintWriter p = new PrintWriter(new BufferedWriter(f));

            for (int i = 0; i < _nodes.size(); i++) {
                // 内容をセットする。
                p.print(_nodes.get(i));
                p.print(",");
                p.print(_cuts.get(i));
                p.print(",");
                p.print(_ct.get(i));
                p.print(",");
                p.print(_mcTime);
                p.print(",");
                p.print(_oh.get(i));
                p.print(",");
                p.print(System.currentTimeMillis());
                p.println();
            }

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
}