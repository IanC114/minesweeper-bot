import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

public class Matrix {
	
	private List<List<Integer>> equations;
	private Map<Integer, Integer> varCol;
	private double[][] matrix;
	private int totalVars;
	private boolean matrixGenerated;
	
	Matrix() {
		this.equations = new ArrayList<>();
		this.varCol = new HashMap<>();
		this.totalVars = 0;
		this.matrixGenerated = false;
	}
	
	public void insertEquation(ArrayList<Integer> row) {
		//Row should be in the format: [x1, x2, x3,...,xn] -> x1 + x2 + x3 = xn
		this.equations.add(row);
		for (int i = 0; i < row.size() - 1; i++) {
			if (!this.varCol.containsKey(row.get(i))) {
				this.varCol.put(row.get(i), totalVars);
				totalVars++;
			}
		}
		this.matrixGenerated = false;
	}
	
	public double[][] get() {
		if (!this.matrixGenerated)
			generateMatrix();

		return this.matrix;
	}
	
	public Map<Integer, Integer> getKey() {
		return this.varCol;
	}
	
	public void computeRREF() {
		if (!this.matrixGenerated)
			generateMatrix();
		
		int totRows = this.matrix.length;
		if (totRows == 0) return;
		int totCols = this.matrix[0].length;
		
		int row = 0;
		int col = 0;
		
		while (row < totRows && col < totCols) {
			
			//Choose correct row for pivot
			if (this.matrix[row][col] == 0) {
				int r = row + 1;
				while (r < totRows && this.matrix[r][col] == 0) {
					r++;
				}
				
				if (r == totRows) {
					col++;
					continue;
				}
				
				if (this.matrix[r][col] != 1) {
					double divisor = this.matrix[r][col];
					for (int i = 0; i < totCols; i++) {
						this.matrix[r][i] /= divisor;
					}
				}
				double[] temp = this.matrix[row];
				this.matrix[row] = this.matrix[r];
				this.matrix[r] = temp;
			}
			
			//Subtract current row from other rows to create pivot
			for (int i = 0; i < totRows; i++) {
				if (i == row) continue;
				
				double factor = -this.matrix[i][col] / this.matrix[row][col];
				
				for (int j = col; j < totCols; j++) {
					this.matrix[i][j] += this.matrix[row][j] * factor;
				}
			}
			
			row++;
			col++;
		}
	}
	
	public void print() {
		if (!this.matrixGenerated) 
			generateMatrix();
		for (double[] row : this.matrix) {
			for (double i : row) {
				System.out.print((int) i + " ");
			}
			System.out.println();
		}
	}
	
	public void clear() {
		this.equations.clear();
		this.varCol.clear();
		this.totalVars = 0;
		this.matrixGenerated = false;
	}
	
	private void generateMatrix() {
		if (this.matrixGenerated) return;
		
		int rows = this.equations.size();
		int cols = totalVars + 1;

		if (rows == 0) {
			this.matrix = new double[0][0];
			return;
		}
		
		this.matrix = new double[rows][cols];
		for (int i = 0; i < rows; i++) {
			Arrays.fill(this.matrix[i], 0);
			
			int varsInEquation = this.equations.get(i).size() - 1;
			
			for (int j = 0; j < varsInEquation; j++) {
				this.matrix[i][varCol.get(this.equations.get(i).get(j))] = 1.0;
			}
			
			matrix[i][cols - 1] = this.equations.get(i).get(varsInEquation);
		}
		
		this.matrixGenerated = true;
	}
}