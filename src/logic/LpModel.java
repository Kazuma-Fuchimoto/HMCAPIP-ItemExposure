package logic;

import ilog.concert.*;
import ilog.concert.cppimpl.IloBoolVar;
import ilog.cplex.IloCplex;
import ilog.cplex.IloCplexModeler;
import util.Constraint;
import util.Item;
import basis.EnumerationType;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Random;

public class LpModel {

    private int itemBankSize;
    public int paraNum;
    private ArrayList<Item> ItemDB = new ArrayList<>();

    public void setConstraint(Constraint con) {
        this.Constraint = con;
        this.ItemDB = Constraint.getItemBank();
    }

    private Random RANDOM = new Random();
    private Constraint Constraint = null;

    public IloNumVar[] NumVars;
    public IloNumExpr[][] InfoNumExprs;

    public IloRange[] DuplicateConstraints;
    public IloRange[] DuplicateConstraintsSubgraph;
    public IloRange[] TestInfomationConstraints;
    public IloRange TestSizeConstraints;

    double[] randoms;

    public boolean subGraphFlag;
    public boolean ipLbInit;
    public boolean isItemExposure;

    public EnumerationType.ObjFuncIP objFuncIP;

    /**
     * Cplexの基本モデルを返却する。
     */
    public IloCplex GetModeler(ArrayList<BitSet> clique, ArrayList<BitSet> subGraph, boolean ipLbInit) {
        try {
            IloCplex cplex = new IloCplex();

            this.itemBankSize = ItemDB.size();

            this.SetRandoms();

            this.CreateConstraints(clique, subGraph, cplex, ipLbInit);

//            //cliqueがnullの場合は重複項目条件はない
//            if (this.DuplicateConstraints != null) {
//                //重複項目条件を設定
//                cplex.add(this.DuplicateConstraints);
//            }

//            //subGraphがnullの場合はSubGraph重複条件はない
//            if (this.DuplicateConstraintsSubgraph != null) {
//                //SubGraph重複項目条件を設定
//                cplex.add(this.DuplicateConstraintsSubgraph);
//            }
//
//            //テスト項目数条件を設定
//            cplex.add(this.TestSizeConstraints);
//
//            //テスト情報量条件を設定
//            cplex.add(this.TestInfomationConstraints);

            //目的関数を設定
            cplex.addMaximize(this.GetObjectiveFunction(cplex));

            return cplex;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Cplexの基本モデルを返却する。
     */
    public IloCplex GetModelerItemExposure(ArrayList<BitSet> clique, ArrayList<BitSet> subGraph, ArrayList<Integer> itemExposures, boolean ipLbInit) {
        try {
            IloCplex cplex = new IloCplex();

            this.itemBankSize = ItemDB.size();

            this.SetRandoms();

            this.CreateConstraints(clique, subGraph, cplex, ipLbInit);

//            //cliqueがnullの場合は重複項目条件はない
//            if (this.DuplicateConstraints != null) {
//                //重複項目条件を設定
//                cplex.add(this.DuplicateConstraints);
//            }

//            //subGraphがnullの場合はSubGraph重複条件はない
//            if (this.DuplicateConstraintsSubgraph != null) {
//                //SubGraph重複項目条件を設定
//                cplex.add(this.DuplicateConstraintsSubgraph);
//            }
//
//            //テスト項目数条件を設定
//            cplex.add(this.TestSizeConstraints);
//
//            //テスト情報量条件を設定
//            cplex.add(this.TestInfomationConstraints);

            //目的関数を設定
            cplex.addMaximize(this.GetObjectiveFunction(cplex));

            return cplex;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private void SetRandoms() {
        this.randoms = new double[itemBankSize];

        //テスト項目のランダムな重み付けを生成
        for (int i =0; i < itemBankSize; i++) {
            this.randoms[i] = RANDOM.nextDouble();
        }
    }

    /**
     * 目的関数を設定
     */
    public IloLinearNumExpr GetObjectiveFunction(IloCplex cplex) {
        try {
//            IloCplex cplex = new IloCplex();

            //目的関数のインスタンス
            IloLinearNumExpr objective = cplex.linearNumExpr();

            //目的関数を設定
            objective.addTerms(this.randoms, this.NumVars);

            return objective;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 基底となるcplexの制約条件を設定
     */
    public void CreateConstraints(ArrayList<BitSet> clique, ArrayList<BitSet> subGraph, IloCplex cplex, boolean ipLbInit) {
        try {
//            IloCplex cplex = new IloCplex();

            int constSize = this.Constraint.theta.size();

            this.NumVars = new IloNumVar[this.itemBankSize];
            this.InfoNumExprs = new IloNumExpr[constSize][this.itemBankSize];
            IloBoolVar[] a = new IloBoolVar[1];

            for (int i = 0; i < itemBankSize; i++) {

                //テスト項目を取得
                Item item = this.ItemDB.get(i);

                //テスト項目の有無をバイナリ変数化
                this.NumVars[i] = cplex.boolVar(item.id);

                //制約条件を保持
                for (int j = 0; j < constSize; j++) {
                    this.InfoNumExprs[j][i] = cplex.prod(item.getInfo(this.Constraint.theta.get(j)), this.NumVars[i]);
                }
            }

            if (clique.size() != 0) {
                this.DuplicateConstraints = new IloRange[clique.size()];
                int conIdx = 0;

                for (BitSet test : clique) {
                    IloNumVar[] itemVars = new IloNumVar[this.Constraint.NumOfItems.get(0)];
                    int idx = 0;

                    for (int i = 0; i < test.length(); i++) {
                        if (test.get(i)) {
                            itemVars[idx] = this.NumVars[i];
                            idx++;
                        }
                    }
                    IloRange range = cplex.addLe(cplex.sum(itemVars), this.Constraint.UBofOverlappingItems.get(0));
//                    this.DuplicateConstraints[conIdx] = range;
//                    conIdx++;
                }
            }

//           if (subGraph != null && 0 < subGraph.size()) {
//               this.DuplicateConstraintsSubgraph = new IloRange[subGraph.size()];
//               int conIdx = 0;
//
//               for (BitSet test : subGraph) {
//                   int idx = 0;
//                   IloNumVar[] vars = new IloNumVar[this.Constraint.NumOfItems.get(0)];
//                   double[] init = new double[test.length()];
//
//                   for (int i = 0; i < test.length(); i++) {
//                        if (test.get(i)) {
//                            vars[idx] = this.NumVars[i];
//                            init[i] = 1.0;
//                            idx++;
//                        } else {
//                            init[i] = 0.0;
//                        }
//                   }
//
//                   //todo:初期解テスト
////                   IloRange range = cplex.addLe(cplex.sum(vars), this.Constraint.NumOfItems.get(0) - 1);
////                   this.DuplicateConstraintsSubgraph[conIdx] = range;
//                   conIdx++;
//                   if (conIdx == subGraph.size()) {
//                       cplex.addMIPStart(this.NumVars, init);
//                   }
//               }
//
//           }

            //制約条件：テスト項目数
            //todo:テスト数が定数になっている。
            this.TestSizeConstraints = cplex.addEq(cplex.sum(NumVars), this.Constraint.NumOfItems.get(0));

            //テスト情報量の配列を初期化
            this.TestInfomationConstraints = new IloRange[constSize];
            //制約条件：テスト情報量
            for (int k = 0; k < constSize; k++) {
                TestInfomationConstraints[k] = cplex.addRange(this.Constraint.InformationLB.get(k), cplex.sum(this.InfoNumExprs[k]), this.Constraint.InformationUB.get(k));
            }

            // RIPMCPはコメントアウト
            if (ipLbInit) {
                if (subGraph != null && 0 < subGraph.size()) {
                    double maxWeight = 0.0;
                    double[] bestSol = new double[this.itemBankSize];

                    for (BitSet node : subGraph) {
                        double weight = 0.0;
                        double[] sol = new double[this.itemBankSize];
                        for (int i = 0; i < this.itemBankSize; i++) {
                            if (node.get(i)) {
                                sol[i] = 1.0;
                                weight += this.randoms[i];
                            } else {
                                sol[i] = 0.0;
                            }
                        }
                        if (maxWeight < weight) {
                            maxWeight = weight;
                            bestSol = sol.clone();
                        }
                    }

                    cplex.addMIPStart(this.NumVars, bestSol);
                }
            }

        } catch (IloException exc) {
            System.err.println("Concert exception caught: " + exc);
        }
    }
}
