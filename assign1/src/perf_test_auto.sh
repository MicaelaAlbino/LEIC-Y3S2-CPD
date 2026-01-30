#!/bin/bash

export LC_NUMERIC="pt_PT.UTF-8"  # Ensures correct decimal separator

runs=10  # Number of executions

# Initialize total values for averaging later
total_time=0
total_L1_DCM=0
total_L2_DCM=0
total_L1_DCM_Perf=0
total_L2_DCM_Perf=0
total_L2_DCA_Perf=0
total_L1_DCA_Perf=0
total_L1_MissRate=0
total_L1_MissRate_Perf=0
total_L2_MissRate=0
total_L1_L2_MissRate=0
total_L1_L2_MissRate_Perf=0
total_L1_DCA_Estimate=0
total_L1_DCA_Perf_Estimate=0

# Test Configuration
option=3
matrix_size=3000
block_size=512

echo "🔄 Running $runs executions with perf and PAPI..."
echo "⚙️  Configuration: Option $option | Matrix ${matrix_size}x${matrix_size} | Block Size ${block_size}"
echo "----------------------------------------------------------------"

for i in $(seq 1 $runs); do
    echo -e "\n⚡ Execution $i:"

    # Capture data with perf + PAPI and save them to respective files
    # For Java
#    taskset -c 2 perf stat --all-user -e L1-dcache-loads,L1-dcache-stores,L1-dcache-load-misses,l2_rqsts.all_demand_references,l2_rqsts.all_demand_miss -x, -o perf_output.txt -- \
#    stdbuf -oL java MatrixProduct <<< "$option 
    # For C/C++ Sequential
#    taskset -c 2 perf stat --all-user -e L1-dcache-loads,L1-dcache-stores,L1-dcache-load-misses,l2_rqsts.all_demand_references,l2_rqsts.all_demand_miss -x, -o perf_output.txt -- \
#    stdbuf -oL ./matrixproduct <<< "$option 
    # For C/C++ Parallel (without locking core)
    perf stat --all-user -e L1-dcache-loads,L1-dcache-stores,L1-dcache-load-misses,l2_rqsts.all_demand_references,l2_rqsts.all_demand_miss -x, -o perf_output.txt -- \
    stdbuf -oL ./matrixproduct <<< "$option 
$matrix_size
$block_size

0" > program_output.txt 2>&1

    # Ensure execution completes before processing results
    sync
    sleep 0.1  # Small delay to avoid incomplete readings

    # ✅ Extract data from perf_output.txt file
    L1_loads=$(awk -F',' 'tolower($3) ~ /l1-dcache-loads/ {gsub(/ /,"",$1); print $1}' perf_output.txt || echo "0")
    L1_stores=$(awk -F',' 'tolower($3) ~ /l1-dcache-stores/ {gsub(/ /,"",$1); print $1}' perf_output.txt || echo "0")
    L1_DCM_Perf=$(awk -F',' 'tolower($3) ~ /l1-dcache-load-misses/ {gsub(/ /,"",$1); print $1}' perf_output.txt || echo "0")
    L2_DCA_Perf=$(awk -F',' 'tolower($3) ~ /l2_rqsts.all_demand_references/ {gsub(/ /,"",$1); print $1}' perf_output.txt || echo "0")
    L2_DCM_Perf=$(awk -F',' 'tolower($3) ~ /l2_rqsts.all_demand_miss/ {gsub(/ /,"",$1); print $1}' perf_output.txt || echo "0")

    # ✅ Extract data from PAPI output in program_output.txt
#    exec_time=$(grep -oP "Time:\s+\K[0-9]+,[0-9]+" program_output.txt | head -1 | tr ',' '.' || echo "0.000") # For Java
    exec_time=$(awk '/Time:/ {print $2}' program_output.txt || echo "0.000") # For PAPI
    MFLOPS=$(awk '/MFLOPS:/ {print $2}' program_output.txt || echo "0.000")  # MFLOPS coming from PAPI
    L1_DCM=$(awk '/L1 DCM:/ {print $3}' program_output.txt || echo "0")  # L1 Misses coming from PAPI
    L2_DCM=$(awk '/L2 DCM:/ {print $3}' program_output.txt || echo "0")  # L2 Misses coming from PAPI

    # ✅ Compute total L1 accesses (sum of loads and stores)
    L1_DCA_Perf=$(awk -v loads="$L1_loads" -v stores="$L1_stores" 'BEGIN {printf "%.0f", loads + stores}')

    # ✅ Estimate L1 DCA using L2 accesses
    L1_DCA_Estimate=$(awk -v dcm="$L1_DCM" -v l2_dca="$L2_DCA_Perf" 'BEGIN {printf "%.0f", dcm + l2_dca}') # For PAPI
    L1_DCA_Perf_Estimate=$(awk -v dcm="$L1_DCM_Perf" -v l2_dca="$L2_DCA_Perf" 'BEGIN {printf "%.0f", dcm + l2_dca}') # For Java

    # ✅ Miss Rate Calculations
    L1_MissRate=$(awk -v dcm="$L1_DCM" -v dca="$L1_DCA_Perf" 'BEGIN {printf "%.2f", (dca > 0) ? (dcm / dca) * 100 : 0}') # For PAPI DCM's
    L1_MissRate_Perf=$(awk -v dcm="$L1_DCM_Perf" -v dca="$L1_DCA_Perf" 'BEGIN {printf "%.2f", (dca > 0) ? (dcm / dca) * 100 : 0}') # For Java(Perf) DCM's
    L2_MissRate=$(awk -v dcm="$L2_DCM_Perf" -v dca="$L2_DCA_Perf" 'BEGIN {dcm+=0; dca+=0; printf "%.2f", (dca > 0) ? (dcm / dca) * 100 : 0}')
    L1_L2_MissRate=$(awk -v l1_dcm="$L1_DCM" -v l2_dcm="$L2_DCM" 'BEGIN {printf "%.2f", (l2_dcm > 0) ? (l1_dcm / l2_dcm) * 100 : 0}') # For PAPI
    L1_L2_MissRate_Perf=$(awk -v l1_dcm="$L1_DCM_Perf" -v l2_dcm="$L2_DCM_Perf" 'BEGIN {printf "%.2f", (l2_dcm > 0) ? (l1_dcm / l2_dcm) * 100 : 0}')

    # ✅ Show full PAPI output before debug output
    cat program_output.txt
    echo -e "\n\n---------------------------------------------------------------"

#    # ✅ Debug: Ensure correct data extraction
#    echo -e "\n🔎 Captured data (execution $i):"
#    echo "Time: $exec_time s"
#    echo "L1 DCM: $L1_DCM | L2 DCM: $L2_DCM"
#    echo "L1 DCM Perf: $L1_DCM_Perf | L2 DCM Perf: $L2_DCM_Perf"
#    echo "L1 DCA Estimate: $L1_DCA_Perf_Estimate | L1 DCA Perf: $L1_DCA_Perf | L2 DCA Perf: $L2_DCA_Perf"
#    echo -e "L1 Miss Rate: ${L1_MissRate}% | L2 Miss Rate: ${L2_MissRate}% | L1 / L2 Miss Rate: ${L1_L2_MissRate}% \n" 
#    echo "-------------------------------------------------"

    # ✅ Accumulate values for final averages
    total_time=$(awk -v t1="$total_time" -v t2="$exec_time" 'BEGIN {print t1 + t2}')
    total_MFLOPS=$(awk -v v1="$total_MFLOPS" -v v2="$MFLOPS" 'BEGIN {print v1 + v2}')
    total_L1_DCM=$(awk -v v1="$total_L1_DCM" -v v2="$L1_DCM" 'BEGIN {print v1 + v2}')
    total_L2_DCM=$(awk -v v1="$total_L2_DCM" -v v2="$L2_DCM" 'BEGIN {print v1 + v2}')
    total_L1_DCM_Perf=$(awk -v v1="$total_L1_DCM_Perf" -v v2="$L1_DCM_Perf" 'BEGIN {print v1 + v2}')
    total_L2_DCM_Perf=$(awk -v v1="$total_L2_DCM_Perf" -v v2="$L2_DCM_Perf" 'BEGIN {print v1 + v2}')
    total_L1_DCA_Perf=$(awk -v v1="$total_L1_DCA_Perf" -v v2="$L1_DCA_Perf" 'BEGIN {print v1 + v2}')
    total_L1_DCA_Estimate=$(awk -v v1="$total_L1_DCA_Estimate" -v v2="$L1_DCA_Estimate" 'BEGIN {print v1 + v2}')
    total_L1_DCA_Perf_Estimate=$(awk -v v1="$total_L1_DCA_Perf_Estimate" -v v2="$L1_DCA_Perf_Estimate" 'BEGIN {print v1 + v2}')
    total_L2_DCA_Perf=$(awk -v v1="$total_L2_DCA_Perf" -v v2="$L2_DCA_Perf" 'BEGIN {print v1 + v2}')
    total_L1_MissRate=$(awk -v v1="$total_L1_MissRate" -v v2="$L1_MissRate" 'BEGIN {print v1 + v2}')
    total_L1_MissRate_Perf=$(awk -v v1="$total_L1_MissRate_Perf" -v v2="$L1_MissRate_Perf" 'BEGIN {print v1 + v2}')
    total_L2_MissRate=$(awk -v v1="$total_L2_MissRate" -v v2="$L2_MissRate" 'BEGIN {print v1 + v2}')
    total_L1_L2_MissRate=$(awk -v v1="$total_L1_L2_MissRate" -v v2="$L1_L2_MissRate" 'BEGIN {print v1 + v2}')
    total_L1_L2_MissRate_Perf=$(awk -v v1="$total_L1_L2_MissRate_Perf" -v v2="$L1_L2_MissRate_Perf" 'BEGIN {print v1 + v2}')
done

# 🏃 Average Calculation
avg_time=$(awk -v v="$total_time" -v n="$runs" 'BEGIN {printf "%.3f", v / n}')
avg_MFLOPS=$(awk -v v="$total_MFLOPS" -v n="$runs" 'BEGIN {printf "%.3f", v / n}')
avg_L1_DCM=$(awk -v v="$total_L1_DCM" -v n="$runs" 'BEGIN {printf "%.0f", v / n}')
avg_L2_DCM=$(awk -v v="$total_L2_DCM" -v n="$runs" 'BEGIN {printf "%.0f", v / n}')
avg_L1_DCM_Perf=$(awk -v v="$total_L1_DCM_Perf" -v n="$runs" 'BEGIN {printf "%.0f", v / n}')
avg_L2_DCM_Perf=$(awk -v v="$total_L2_DCM_Perf" -v n="$runs" 'BEGIN {printf "%.0f", v / n}')
avg_L1_DCA_Perf=$(awk -v v="$total_L1_DCA_Perf" -v n="$runs" 'BEGIN {printf "%.0f", v / n}')
avg_L1_DCA_Estimate=$(awk -v v="$total_L1_DCA_Estimate" -v n="$runs" 'BEGIN {printf "%.0f", v / n}')
avg_L1_DCA_Perf_Estimate=$(awk -v v="$total_L1_DCA_Perf_Estimate" -v n="$runs" 'BEGIN {printf "%.0f", v / n}')
avg_L2_DCA_Perf=$(awk -v v="$total_L2_DCA_Perf" -v n="$runs" 'BEGIN {printf "%.0f", v / n}')
avg_L1_MissRate=$(awk -v v="$total_L1_MissRate" -v n="$runs" 'BEGIN {printf "%.2f", v / n}')
avg_L1_MissRate_Perf=$(awk -v v="$total_L1_MissRate_Perf" -v n="$runs" 'BEGIN {printf "%.2f", v / n}')
avg_L2_MissRate=$(awk -v v="$total_L2_MissRate" -v n="$runs" 'BEGIN {printf "%.2f", v / n}')
avg_L1_L2_MissRate=$(awk -v v="$total_L1_L2_MissRate" -v n="$runs" 'BEGIN {printf "%.2f", v / n}')
avg_L1_L2_MissRate_Perf=$(awk -v v="$total_L1_L2_MissRate_Perf" -v n="$runs" 'BEGIN {printf "%.2f", v / n}')

# 🎯 Display Final Results
#echo -e "\n---------------------------------------------------------------
echo "🎯 Average results after $runs executions:"
echo "⏱️  Execution time: $avg_time seconds"
echo "📦 MFLOPS: $avg_MFLOPS MFLOPS"
echo "📚 L1 DCM: $avg_L1_DCM"
echo "📦 L2 DCM: $avg_L2_DCM"
echo "📚 L1 DCM Perf: $avg_L1_DCM_Perf"
echo "📦 L2 DCM Perf: $avg_L2_DCM_Perf"
echo "🧭 L1 DCA Perf: $avg_L1_DCA_Perf"
echo "🧭 L2 DCA Perf: $avg_L2_DCA_Perf"
echo "🧭 L1 DCA Estimate Perf: $avg_L1_DCA_Perf_Estimate"
echo "🧭 L1 DCA Estimate (PAPI + Perf): $avg_L1_DCA_Estimate"
echo "📉 L1 Miss Rate (PAPI + Perf): ${avg_L1_MissRate}%"
echo "📉 L1 Miss Rate Perf: ${avg_L1_MissRate_Perf}%"
echo "📉 L2 Miss Rate Perf: ${avg_L2_MissRate}%"
echo "📉 L1 / L2 Miss Rate: ${avg_L1_L2_MissRate}%"
echo "📉 L1 / L2 Miss Rate Perf: ${avg_L1_L2_MissRate_Perf}%"
echo "---------------------------------------------------------------"
