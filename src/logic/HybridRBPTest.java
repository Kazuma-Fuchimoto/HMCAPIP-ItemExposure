package logic;

import java.io.File;
import java.io.PrintWriter;
import java.text.DecimalFormat;
import java.util.ArrayList;

import util.Constraint;
import util.Item;
import util.Reader;
import util.SimulationItemGenerator;

public class HybridRBPTest extends Thread {


    public static int Loops = 1;
    public static String[] Sizes = {"100"};
    public static String[] Constraints = {"test001_100.csv"};

    public static DecimalFormat df = new DecimalFormat("0000");

    public int SizeIdx;
    public int LoopIdx;
    public int ConstIdx;

    HybridRBPTest(int sizeIdx, int loopIdx, int constIdx) {
        this.SizeIdx = sizeIdx;
        this.LoopIdx = loopIdx;
        this.ConstIdx = constIdx;
    }

    public void run() {
        String filename = ".//ItemDB//" + df.format(Integer.parseInt(this.Sizes[this.SizeIdx])) + "_" + this.df.format(this.LoopIdx) + ".csv";
        this.CreateItemDataBase(filename, Integer.parseInt(this.Sizes[this.SizeIdx]));

        Constraint con = Reader.ConstraintRead(".//Constraint//" + Constraints[this.ConstIdx]);
        ArrayList<Item> itmdb = Reader.itemDBRead(filename);
        HybridRBP model = new HybridRBP();
        //model.timeOver = 1000.0 * 60 * 60 * 6;
        model.timeOver = 1000.0 * 60 * 5;
        con.setItemBank(itmdb);
        model.SetConstraint(con);

        PrintWriter log = null;
        try {
            log = new PrintWriter(".//log//" + df.format(Integer.parseInt(Sizes[this.SizeIdx])) + "_" + df.format(this.LoopIdx) + "Hy4mcp.csv" + this.Constraints[this.ConstIdx] + "HLNS_mcp.log");
        } catch (Exception e) {
            e.printStackTrace();
        }

        model.Log = log;

        model.Generate();
        System.out.println(model.result.size());
        model.OutputResult(df.format(Integer.parseInt(this.Sizes[this.SizeIdx])) + "_" + this.df.format(this.LoopIdx) + "_" + this.Constraints[this.ConstIdx] + ".csv");
    }

    public static void main(String[] args) {
        System.out.println("Test");

        for (int s = 0; s < Sizes.length; s++) {
            for (int c = 0; c < Constraints.length; c++) {
                for (int l = 0; l < Loops; l++) {
                    HybridRBPTest test = new HybridRBPTest(s, l, c);
                    test.start();
                    //並列実行しない場合は以下の呼び出しを行う。
                    //test.run();
                }
            }
        }
    }

    private void CreateItemDataBase(String filename, int size) {
        File file = new File(filename);
        if (file.exists()) {
            return;
        } else {
            SimulationItemGenerator.num = size;
            SimulationItemGenerator.ITEMDBPATH = filename;
            SimulationItemGenerator.field = new String[] {"A"};
            SimulationItemGenerator.main(null);
        }
    }
}
