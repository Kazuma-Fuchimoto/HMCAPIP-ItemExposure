package basis;

import logic.IPResultModel;
import logic.LpModel;
import logic.LpSearch;
import util.Constraint;
import util.Item;

import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class BaseMultiThreadSolver implements IMultiThreadSolver {
    private String PATH = ".//";
    private String LOG_PATH = PATH + "log//";

    private boolean debug = true;

    private ArrayList<Item> ItemDB = new ArrayList<>();

    public void setConstraint(util.Constraint con) {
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

    public ArrayList<BitSet> Assemble(ArrayList<BitSet> clique, int parallelNumber) {
        ArrayList<BitSet> result = null;
        ArrayList<BitSet> solutions = null;
        boolean hasEdge = true;

        //基底となるモデルを生成する。
        LpModel baseModel = new LpModel();
        //モデルの制約情報を設定
        baseModel.setConstraint(this.Constraint);

        do {
            //スレッド管理サービス
            final ExecutorService executor = Executors.newCachedThreadPool();
            //スレッドを投げたクラスのCallMethodを呼び出し、その戻り値を格納するリスト
            ArrayList<Future<IPResultModel>> list = new ArrayList<>();

            //整数計画法を並列処理
            for (int i = 0; i < parallelNumber; i++) {
                LpSearch solver = new LpSearch();
                solver.Cplex = baseModel.GetModeler(clique, solutions, false);
                solver.NumVars = baseModel.NumVars;
                solver.itemBankSize = this.ItemDB.size();
                solver.threadNum = this.threadNum;

                //Executorがスレッドを投げて管理
                Future<IPResultModel> future = executor.submit(solver);
                //戻り値管理用のリストに追加
                list.add(future);
            }

            //探索が終了した順番に解を取り出す。

        } while(solutions != null && hasEdge);




        return result;
    }

    public boolean AddSubGraph(ArrayList<BitSet> addTests, ArrayList<BitSet> subGraph) {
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
