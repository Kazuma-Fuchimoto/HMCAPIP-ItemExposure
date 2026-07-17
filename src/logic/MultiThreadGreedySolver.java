package logic;

import util.Constraint;
import util.Item;
import util.graph.GraphStructure;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Iterator;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

// 最大クリーク探索を行わずに複数の節点を追加する方法（特に大きいクリークに対して有効と考える。
public class MultiThreadGreedySolver {
    private String PATH = ".//";
    private String LOG_PATH = PATH + "log//";

    private boolean debug = true;

    private ArrayList<Item> ItemDB = new ArrayList<>();

    public void setConstraint(Constraint con) {
        this.Constraint = con;
        this.ItemDB = Constraint.getItemBank();
    }

    private Constraint Constraint = null;

    public long st;
    public double limit;

    public int TotalSolutions = 0;
    private boolean FullEdge;

    public int threadNum;

    public BitSet[] SubGraph;

    /**
     * 初期解に探索済のクリークを持つ場合のアセンブラ
     */
    public ArrayList<BitSet> assemble(ArrayList<BitSet> clique, boolean output, int parallelNum) {
        if (this.Constraint == null) {
            System.out.println("テスト条件が設定されていません");
            return null;
        } else {

            ArrayList<BitSet> result = null;
            ArrayList<BitSet> solutions = null;

            //基底となるモデルを生成する。
            LpModel baseModel = new LpModel();
            //モデルの基本情報を設定
            baseModel.setConstraint(this.Constraint);
            //整数計画法のモデルの制約条件を設定
            //todo:モデルの制約条件は共通なので、処理を統一したい
            //todo:ソルバーの加減で工夫しないとできなさそう。
//            baseModel.CreateConstraints(clique);

            boolean hasEdge = true;

            do {
                //スレッド管理サービス
                final ExecutorService executor = Executors.newCachedThreadPool();
                //スレッドを投げたクラスのCallメソッドを呼び出し、その戻り値を格納するリスト
                ArrayList<Future<IPResultModel>> list = new ArrayList<>();

                //todo:整数計画法をマルチスレッドで解く
                //todo:マルチスレッドの数はコンストラクタで設定する。
                for (int i = 0; i < parallelNum; i++) {

                    LpSearch solver = new LpSearch();
                    solver.Cplex = baseModel.GetModeler(clique, solutions, false);
                    solver.NumVars = baseModel.NumVars;
                    solver.itemBankSize = this.ItemDB.size();
                    solver.threadNum = this.threadNum;

                    //Executorがスレッドを投げて管理する。
                    Future<IPResultModel> future = executor.submit(solver);
                    //戻り値管理用のリストに追加する。
                    list.add(future);
                }

                //探索が終了した順番に解を取り出す。
                for (Future<IPResultModel> future : list) {
                    try {
                        //探索解を取得
                        IPResultModel ret = future.get();

                        //探索解が見つかった場合は全て追加
                        if (ret != null && 0 < ret.results.size()) {
                            //最初に終了したスレッドの場合はインスタンスを初期化
                            if (solutions == null) {
                                solutions = new ArrayList<>();
                            }
                            hasEdge = this.AddSubGraph(ret.results, solutions);
                            if (hasEdge) {
                                //探索結果は全て追加
                                solutions.addAll(ret.results);
                            } else {
                                // 現在動作中のスレッドを停止する。
                                executor.shutdownNow();
                                break;
                            }
                        }

                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }

                //JVMを正常終了するために必ず呼ぶ（呼ばないとスレッドが残り続ける。
                executor.shutdown();

                //制限時間に達していた場合、探索解を返す。
                if (this.limit < (System.currentTimeMillis() - this.st)) {
                    break;
                }

            } while (solutions != null && hasEdge);

            //追加可能なテストが発見出来た場合
            if (solutions != null && 0 < solutions.size()) {
                //発見した探索解の個数を記録する。
                this.TotalSolutions += solutions.size();
                //貪欲法では探索解が全て追加可能な節点
                result = solutions;
                //解サイズとクリークサイズの関係をCSVに出力
                if (output) {
                    //todo:毎回ログに吐き出そうとすると、スレッドが溢れてエラーを引き起こすため、コメントアウト
                    //todo:一定時間でログに出力するように外側から制御中
                    //this.ExportCsv(solutions.size(), result.size(), clique.size());
                }
            }

            return result;
        }
    }

    private boolean AddSubGraph(ArrayList<BitSet> addTests, ArrayList<BitSet> subGraph) {
        if (this.SubGraph == null) {
            this.SubGraph = new BitSet[1];
            BitSet first = new BitSet();
            first.clear(0);
            this.SubGraph[0] = first;
            return true;
        }

        System.out.println("-----CreateSubGraph-----");
        ArrayList<BitSet> graphBitSets = new ArrayList<>(Arrays.asList(this.SubGraph.clone()));

        for (int i = 0; i < addTests.size(); i++) {
            BitSet addTest = new BitSet();

            for (int j = 0; j < subGraph.size(); j++) {
                BitSet testjNode = (BitSet) this.SubGraph[j].clone();
                BitSet testj = (BitSet) subGraph.get(j).clone();

                testj.and(addTests.get(i));
                boolean hasEdge = this.Constraint.overlapCheck(testj);

                if (!hasEdge) {
                    return false;
                }

                testjNode.set(subGraph.size() + i, hasEdge);
                addTest.set(j, hasEdge);

                graphBitSets.set(j, testjNode);
            }
            addTest.clear(subGraph.size() + i);
            graphBitSets.add(addTest);
        }
        System.out.println("-----DoneSubGraph");

        this.SubGraph = graphBitSets.toArray(new BitSet[graphBitSets.size()]);

        return true;
    }
}