package logic;

import basis.EnumerationType;
import ilog.concert.*;
import ilog.cplex.IloCplex;
import util.Constraint;
import util.Item;

import java.util.*;

import static org.apache.commons.math3.stat.StatUtils.normalize;

public class LpModelItemMinMax {

    private int itemBankSize;
    public int paraNum;
    private ArrayList<Item> ItemDB = new ArrayList<>();
    HashMap<Integer, HashMap<String, Number>> eliminate;

    public void setConstraint(Constraint con) {
        this.Constraint = con;
        this.ItemDB = Constraint.getItemBank();
    }

    private Random RANDOM = new Random();
    private Constraint Constraint = null;

    public IloNumVar y;
    public final int NO_TEST = 10;
    public IloNumVar[] NumVars;
    public IloNumExpr[][] InfoNumExprs;
    public IloNumExpr[][] InfoNumExprs_neg;

    public IloRange[] DuplicateConstraints;
    public IloRange[] DuplicateConstraintsSubgraph;
    public IloRange[] TestInfomationConstraints;
    public IloRange TestSizeConstraints;

    double[] randoms;
    double[] lg;

    public boolean subGraphFlag;
    public boolean ipLbInit;
    public double[] ItemExposures;

    public EnumerationType.ObjFuncIP objFuncIP;

    ArrayList<Integer> notEligibleItemList;
    ArrayList<Integer> penaltyList;

    private int BIG_M = 2;

    /**
     * 0: 乱数のみ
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
    private int penalty_ptn = 0;

    /**
     * Cplexの基本モデルを返却する。
     */
    public IloCplex GetModeler(ArrayList<BitSet> clique, ArrayList<BitSet> subGraph, boolean ipLbInit, int graphSize, HashMap<Integer, HashMap<String, Number>> _eliminate, double r_max, double omega, double beta, int penalty_ptn) {
        try {
            this.penalty_ptn = penalty_ptn;

            IloCplex cplex = new IloCplex();

            this.itemBankSize = ItemDB.size();

            this.eliminate = _eliminate;

            //this.SetRandoms(graphSize, _eliminate, r_max, omega, beta);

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

            cplex.addMinimize(this.y);
            //目的関数を設定
            //cplex.addMinimize(this.GetObjectiveFunction(cplex));
            /*
            if (this.penalty_ptn == 2 || this.penalty_ptn == 3 || this.penalty_ptn == 4 ||
                    this.penalty_ptn == 6 || this.penalty_ptn == 7 || this.penalty_ptn == 9 || this.penalty_ptn == 10
                    || this.penalty_ptn == 12 || this.penalty_ptn == 13) {
                cplex.addMaximize(this.GetObjectiveFunctionBigM(cplex));
            } else {
                cplex.addMaximize(this.GetObjectiveFunction(cplex));
            }
             */
            // 出力を切る
            cplex.setOut(null);
            cplex.exportModel("test.Lp");

            return cplex;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private void SetRandoms(int graphSize, HashMap<Integer, HashMap<String, Number>> _eliminate, double r_max, double omega, double beta) {
        this.lg = new double[0];
        if (0.0 < Arrays.stream(this.ItemExposures).sum()) {
            if (1 <= this.penalty_ptn && this.penalty_ptn <= 3) {
                this.lg = this.logistic(normalize(this.ItemExposures));
            } else if (5 <= this.penalty_ptn && this.penalty_ptn <= 7) {
                this.lg = this.relu(normalize(this.ItemExposures));
            } else if (8 <= this.penalty_ptn && this.penalty_ptn <= 10) {
                this.lg = this.softplus(normalize(this.ItemExposures));
            } else if (11 <= this.penalty_ptn && this.penalty_ptn <= 13) {
                this.lg = this.softmax(normalize(this.ItemExposures));
            }
        }
        boolean first = (this.lg.length == 0 ? true : false);
        this.randoms = new double[itemBankSize];

        this.notEligibleItemList = new ArrayList<>();
        this.penaltyList = new ArrayList<>();
        //テスト項目のランダムな重み付けを生成
        for (int i = 0; i < itemBankSize; i++) {
            if (first) {
                this.randoms[i] = RANDOM.nextDouble();
            } else {
//                this.randoms[i] = RANDOM.nextDouble();
                if (this.penalty_ptn == 1 || this.penalty_ptn == 3 ||
                        this.penalty_ptn == 5 || this.penalty_ptn == 7 || this.penalty_ptn == 8 || this.penalty_ptn == 10
                        || this.penalty_ptn == 11 || this.penalty_ptn == 13) {
                    this.randoms[i] = RANDOM.nextDouble() - this.lg[i];
                } else {
                    this.randoms[i] = RANDOM.nextDouble();
                }
                if (RANDOM.nextDouble() < this.lg[i]) {
                    this.penaltyList.add(i);
                }

//                this.randoms[i] = RANDOM.nextDouble() + lg[i];
//                this.randoms[i] = (RANDOM.nextDouble() + lg[i]) / 2;
//                this.randoms[i] = RANDOM.nextDouble();

                if (this.penalty_ptn == 4) {
                    if (_eliminate.get(i) == null) {
                        HashMap<String, Number> init_eliminate_entry = new HashMap<>();
                        init_eliminate_entry.put("alpha", 0);
                        init_eliminate_entry.put("epsilon", 0);
                        _eliminate.put(i,init_eliminate_entry);
                    }
                    HashMap<String, Number> eliminateEntry = _eliminate.get(i);
                    double alpha = eliminateEntry.get("alpha").doubleValue();
                    double epsilon = eliminateEntry.get("epsilon").doubleValue();
                    double eligibleRate = 1.0;

                    if (alpha != 0 && graphSize != 0) {
                        double exposure_rate = alpha / graphSize;
                        if (exposure_rate < r_max) {
                            beta = 1.0;
                        }

                        // double bef_eliminate = _eliminate.containsKey(i) ? _eliminate.get(i) : 1;
                        // double eliminate_rate = 0.03 / (this.ItemExposures[i] / graphSize) * bef_eliminate;
                        eligibleRate = Math.min(Math.pow((r_max / exposure_rate), beta) * epsilon / graphSize, 1.0);
                        System.out.println(eligibleRate);
                    }

                    eliminateEntry.put("epsilon", omega * epsilon);
                    if (eligibleRate < RANDOM.nextDouble()) {
                        this.notEligibleItemList.add(i);
                    } else {
                        eliminateEntry.put("epsilon", epsilon + 1);
                    }
                }
                /* ここはLinden's Big-Mのときに使う
                if (_eliminate.get(i) == null) {
                    HashMap<String, Number> init_eliminate_entry = new HashMap<>();
                    init_eliminate_entry.put("alpha", 0);
                    init_eliminate_entry.put("epsilon", 0);
                   _eliminate.put(i,init_eliminate_entry);
                }
                HashMap<String, Number> eliminateEntry = _eliminate.get(i);
                double alpha = eliminateEntry.get("alpha").doubleValue();
                double epsilon = eliminateEntry.get("epsilon").doubleValue();
                double eligibleRate = 1.0;

                if (alpha != 0 && graphSize != 0) {
                    double exposure_rate = alpha / graphSize;
                    if (exposure_rate < r_max) {
                        beta = 1.0;
                    }

                    // double bef_eliminate = _eliminate.containsKey(i) ? _eliminate.get(i) : 1;
                    // double eliminate_rate = 0.03 / (this.ItemExposures[i] / graphSize) * bef_eliminate;
                    eligibleRate = Math.min(Math.pow((r_max / exposure_rate), beta) * epsilon / graphSize, 1.0);
                }

                eliminateEntry.put("epsilon", omega * epsilon);
                if (eligibleRate < RANDOM.nextDouble()) {
                    this.notEligibleItemList.add(i);
                } else {
                    eliminateEntry.put("epsilon", epsilon + 1);
                }
                 */

            }
        }
    }

    private double[] logistic(double[] targets) {
        double a = 1.0;
        double b = 1.0;
        //double c = 1.0;
        double c = -1.0;

        double[] rets = new double[targets.length];
        for (int idx = 0; idx < targets.length; idx++) {
            rets[idx] = a / (b + Math.pow(Math.E, c * targets[idx]));
        }
        return rets;
    }

    private double[] relu(double[] targets) {
        double[] rets = new double[targets.length];
        for (int i = 0; i < targets.length; i++) {
            rets[i] = Math.max(0.0, targets[i]);
        }
        return rets;
    }

    private double[] softplus(double[] targets) {
        double[] rets = new double[targets.length];
        for (int i = 0; i < targets.length; i++) {
            rets[i] = Math.log(1.0 + Math.exp(targets[i]));
        }
        return rets;
    }

    private double[] softmax(double[] targets) {
        double max = Double.NEGATIVE_INFINITY;
        for (double val : targets) {
            if (val > max) max = val;
        }

        double sumExp = 0.0;
        double[] expVals = new double[targets.length];
        for (int i = 0; i < targets.length; i++) {
            expVals[i] = Math.exp(targets[i] - max); // for numerical stability
            sumExp += expVals[i];
        }

        double[] rets = new double[targets.length];
        for (int i = 0; i < targets.length; i++) {
            rets[i] = expVals[i] / sumExp;
        }

        return rets;
    }

    private double[] tanh(double[] targets) {
        double[] rets = new double[targets.length];
        for (int idx = 0; idx < targets.length; idx++) {
            // 符号反転してから代入するため、通常と逆
            double e_plus = Math.pow(Math.E, -1 * targets[idx]);
            double e_minus = Math.pow(Math.E, targets[idx]);

            rets[idx] = (e_plus - e_minus) / (e_plus + e_minus);
        }
        return rets;
    }

    private void SetItemExposuresRandom(ArrayList<Integer> item_exposures) {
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

    public IloLinearNumExpr GetObjectiveFunctionBigM(IloCplex cplex) {
        try {
//            IloCplex cplex = new IloCplex();

            //目的関数のインスタンス
            IloLinearNumExpr objective = cplex.linearNumExpr();

            //目的関数を設定
            objective.addTerms(this.randoms, this.NumVars);

            double bigM = -2.0;

            if (this.penalty_ptn == 2 || this.penalty_ptn == 3) {
                this.penaltyList.forEach(item -> {
                    try {
                        objective.addTerm(bigM, this.NumVars[item]);
                    } catch (IloException e) {
                        throw new RuntimeException(e);
                    }
                });
            } else if (this.penalty_ptn == 4) {
                this.notEligibleItemList.forEach(item -> {
                    try {
                        objective.addTerm(bigM, this.NumVars[item]);
                    } catch (IloException e) {
                        throw new RuntimeException(e);
                    }
                });
            }

            /*
            this.notEligibleItemList.forEach(item -> {
                try {
                    objective.addTerm(bigM, this.NumVars[item]);
                } catch (IloException e) {
                    throw new RuntimeException(e);
                }
            });
             */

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
            double[] targets = {2.2, 3.4, 3.4, 3.4, 2.2};

            this.y = cplex.numVar(0, 10000000, "y");
            this.NumVars = new IloNumVar[this.itemBankSize * NO_TEST];
//            this.NumVars = new IloNumVar[this.itemBankSize];
            this.InfoNumExprs = new IloNumExpr[constSize * NO_TEST][this.itemBankSize];
            this.InfoNumExprs_neg = new IloNumExpr[constSize * NO_TEST][this.itemBankSize];

            for (int i = 0; i < itemBankSize * NO_TEST; i++) {
                int idx = i % itemBankSize;
                int cnt_test = i / itemBankSize;

                //テスト項目を取得
                Item item = this.ItemDB.get(idx);

                //テスト項目の有無をバイナリ変数化
                this.NumVars[i] = cplex.boolVar(item.id + "_" + Integer.toString(i));

                //制約条件を保持
                for (int j = 0; j < constSize; j++) {
                    int idx_j = j + cnt_test * constSize;
                    this.InfoNumExprs[idx_j][idx] = cplex.prod(item.getInfo(this.Constraint.theta.get(j)), this.NumVars[i]);
                }
            }

            /*
            if (clique.size() != 0) {
                this.DuplicateConstraints = new IloRange[clique.size()];
                int conIdx = 0;

                for (BitSet test : clique) {
                    IloNumVar[] itemVars = new IloNumVar[this.Constraint.NumOfItems.stream().mapToInt(Integer::intValue).sum()];
                    int idx = 0;

                    for (int i = 0; i < test.length(); i++) {
                        if (test.get(i)) {
                            itemVars[idx] = this.NumVars[i];
                            idx++;
                        }
                    }
                    int oc_ub = this.Constraint.UBofOverlappingItems.stream().mapToInt(Integer::intValue).sum();
                    IloRange range = cplex.addLe(cplex.sum(itemVars), oc_ub);
//                    this.DuplicateConstraints[conIdx] = range;
//                    conIdx++;
                }
            }
             */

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

            /*
            if (1 < this.Constraint.Fields.size()) {
                for (int i = 0; i < this.Constraint.Fields.size(); i++) {
                    List<IloNumVar> tempList = new ArrayList<>();
                    String targetField = this.Constraint.Fields.get(i);

                    for (int j = 0; j < this.itemBankSize; j++) {
                        if (this.ItemDB.get(j).field.equals(targetField)) {
                            tempList.add(this.NumVars[j]);
                        }
                    }
                    IloNumVar[] fieldsVars = tempList.toArray(new IloNumVar[0]);

                    IloRange fieldsList = cplex.addEq(cplex.sum(fieldsVars), this.Constraint.NumOfItems.get(i));
                }
            }
             */

            //制約条件：テスト項目数
            //todo:テスト数が定数になっている。
            for (int i = 0; i < NO_TEST; i++) {
                IloLinearNumExpr sumExpr = cplex.linearNumExpr();

                // i番目のテストに対応する itemBankSize 個の変数を和に加える
                for (int j = 0; j < itemBankSize; j++) {
                    int idx = i * itemBankSize + j;
                    sumExpr.addTerm(1.0, this.NumVars[idx]);

                    if (i == 0) {
                        IloLinearNumExpr sumExprOC = cplex.linearNumExpr();
                        for (int l = 0; l < NO_TEST; l++) {
                            int idx_num = l * itemBankSize + j;
                            sumExprOC.addTerm(1.0, this.NumVars[idx_num]);
                        }
                        cplex.addLe(sumExprOC, 1);
                    }
                }

                //制約条件：テスト情報量
                for (int k = 0; k < constSize; k++) {
                    int idx_k = k + i * constSize;
                    cplex.addLe(cplex.sum(cplex.sum(this.InfoNumExprs[idx_k]), -targets[k]), y);
                    cplex.addLe(cplex.sum(targets[k], cplex.prod(-1.0, cplex.sum(this.InfoNumExprs[idx_k]))), y);
                }


                // 例: 各テストでは必ずちょうど NumOfItems 個のアイテムを選ぶ制約
                cplex.addEq(sumExpr, this.Constraint.NumOfItems.stream().mapToInt(Integer::intValue).sum());
            }
            //this.TestSizeConstraints = cplex.addEq(cplex.sum(NumVars), this.Constraint.NumOfItems.stream().mapToInt(Integer::intValue).sum());

            //テスト情報量の配列を初期化
//            this.TestInfomationConstraints = new IloRange[constSize];
            //制約条件：テスト情報量
//            for (int k = 0; k < constSize; k++) {
//                TestInfomationConstraints[k] = cplex.addRange(this.Constraint.InformationLB.get(k), cplex.sum(this.InfoNumExprs[k]), this.Constraint.InformationUB.get(k));
//            }

            // RIPMCPはコメントアウト
            /*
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
             */

        } catch (IloException exc) {
            System.err.println("Concert exception caught: " + exc);
        }
    }
}
