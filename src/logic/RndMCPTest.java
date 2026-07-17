package logic;

import util.Constraint;
import util.Item;
import util.Reader;
import util.Conditioner;

import java.io.File;
import java.text.DecimalFormat;
import java.util.ArrayList;


public class RndMCPTest extends Thread {
	public static int roop =1;
	public static String[] Sizes = {"292"};  //"292", "500","1000","2000", "978"
	//グループの項目数10~50,100,200の7つ×重複項目数0~10の11つ×情報量の制限，低中高の3つ
	private static int[] NoGroupItem = {50};//30,40,50,100,200
	private static int[] NoOverlapItem = {25}; //0,5,10,25,50,100
	private double[][][] ConInfo = {
//			{{-2,12,8},    {-1,14,10},    {0,14,10},    {1,14,10},    {2,12,8}},
//			{{-2,12+1,8-1},{-1,14+1,10-1},{0,14+1,10-1},{1,14+1,10-1},{2,12+1,8-1}},
			{{-2,12-1,8+1},{-1,14-1,10+1},{0,14-1,10+1},{1,14-1,10+1},{2,12-1,8+1}}
	};
	public static String[] Constraints = new String[NoGroupItem.length*NoOverlapItem.length*3];
	public static DecimalFormat df = new DecimalFormat("0000");
	public static boolean debug = true;
	
	public int s_Sizes;
	public int c_Constraints;
	public int r_roop;
	
	RndMCPTest(int _s_Sizes, int _c_Constraints, int _r_roop){
		s_Sizes = _s_Sizes;
		c_Constraints = _c_Constraints;
		r_roop = _r_roop;
	}
	
	//@Override
	public void runTest() {
		try {
			double ran = Math.random() * 10;
			Thread.sleep((long) (ran * 1000));
			if(debug)System.out.println("s:"+s_Sizes+",c:"+c_Constraints+"r:"+r_roop);
		} catch (InterruptedException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}
	
	@Override
	public void run() {
		if(debug)System.out.println("-----RandMCPTest.run()-----");
		if(debug)System.out.println("roop:"+roop);
		String filename = ".//ItemDB//"+df.format(Integer.parseInt(Sizes[s_Sizes]))+"_"+df.format(r_roop)+".csv";
		if(debug)System.out.println("filename:"+filename);
		File file = new File(filename);
		
		if (file.exists()){
		}else{
			System.out.println("アイテムバンクのファイルがありません。");
			System.exit(0);
		}
		
		ArrayList<Item> itmdb = Reader.itemDBRead(filename);
		int noGroupItem = Reader.getNoGroupItem(c_Constraints, NoGroupItem, NoOverlapItem, ConInfo);
		ConInfo = new Conditioner(itmdb, NoGroupItem[noGroupItem]).execute();
		
		//Constraint con = Reader.ConstraintRead(".//Constraint//"+Constraints[c]);
		Constraint con = Reader.ConstraintRead(c_Constraints, NoGroupItem, NoOverlapItem, ConInfo);
		if(debug)System.out.println("--Constraint--");
		if(debug)con.print();
		
		RndMCP rnd = new RndMCP();
		rnd.C1=10000;
		rnd.C2=1000.0*900;
		rnd.timeOver=1000.0*60*60*0.5;
//		rnd.TimeOver=1000.0*60*60*6;
//		rnd.TimeOver=1000.0*60*60*0.25;
		con.setItemBank(itmdb);
		rnd.SetConstraint(con);
		rnd.Generate();
		System.out.println(rnd.result.size());

		//rnd.OutputResult(df.format(Integer.parseInt(Sizes[s]))+"_"+df.format(r)+".csv"+Constraints[c]+".csv");
		String constraintName = Reader.getConstraintName(c_Constraints, NoGroupItem, NoOverlapItem, ConInfo);
		rnd.OutputResult(df.format(Integer.parseInt(Sizes[s_Sizes]))+"_"+df.format(r_roop)+"_"+constraintName+"_ConstAdjust.csv");
	}
	
	public static void main(String[] args){
		if(debug)System.out.println("-----RandMCPTest.java-----");
		for(int s = 0;s<Sizes.length;s++){
			if(debug)System.out.println("Sizes.length:"+Sizes.length);
			for(int c=0;c<Constraints.length;c++){
				if(debug)System.out.println("Constraints.length:"+Constraints.length);
				for(int r =0;r<roop;r++){
					RndMCPTest randMCPTest = new RndMCPTest(s, c, r);
					randMCPTest.start();
					//randMCPTest.run();
				}
			}
		}
	}
}
