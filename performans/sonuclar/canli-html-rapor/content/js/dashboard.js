/*
   Licensed to the Apache Software Foundation (ASF) under one or more
   contributor license agreements.  See the NOTICE file distributed with
   this work for additional information regarding copyright ownership.
   The ASF licenses this file to You under the Apache License, Version 2.0
   (the "License"); you may not use this file except in compliance with
   the License.  You may obtain a copy of the License at

       http://www.apache.org/licenses/LICENSE-2.0

   Unless required by applicable law or agreed to in writing, software
   distributed under the License is distributed on an "AS IS" BASIS,
   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
   See the License for the specific language governing permissions and
   limitations under the License.
*/
var showControllersOnly = false;
var seriesFilter = "";
var filtersOnlySampleSeries = true;

/*
 * Add header in statistics table to group metrics by category
 * format
 *
 */
function summaryTableHeader(header) {
    var newRow = header.insertRow(-1);
    newRow.className = "tablesorter-no-sort";
    var cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 1;
    cell.innerHTML = "Requests";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 3;
    cell.innerHTML = "Executions";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 7;
    cell.innerHTML = "Response Times (ms)";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 1;
    cell.innerHTML = "Throughput";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 2;
    cell.innerHTML = "Network (KB/sec)";
    newRow.appendChild(cell);
}

/*
 * Populates the table identified by id parameter with the specified data and
 * format
 *
 */
function createTable(table, info, formatter, defaultSorts, seriesIndex, headerCreator) {
    var tableRef = table[0];

    // Create header and populate it with data.titles array
    var header = tableRef.createTHead();

    // Call callback is available
    if(headerCreator) {
        headerCreator(header);
    }

    var newRow = header.insertRow(-1);
    for (var index = 0; index < info.titles.length; index++) {
        var cell = document.createElement('th');
        cell.innerHTML = info.titles[index];
        newRow.appendChild(cell);
    }

    var tBody;

    // Create overall body if defined
    if(info.overall){
        tBody = document.createElement('tbody');
        tBody.className = "tablesorter-no-sort";
        tableRef.appendChild(tBody);
        var newRow = tBody.insertRow(-1);
        var data = info.overall.data;
        for(var index=0;index < data.length; index++){
            var cell = newRow.insertCell(-1);
            cell.innerHTML = formatter ? formatter(index, data[index]): data[index];
        }
    }

    // Create regular body
    tBody = document.createElement('tbody');
    tableRef.appendChild(tBody);

    var regexp;
    if(seriesFilter) {
        regexp = new RegExp(seriesFilter, 'i');
    }
    // Populate body with data.items array
    for(var index=0; index < info.items.length; index++){
        var item = info.items[index];
        if((!regexp || filtersOnlySampleSeries && !info.supportsControllersDiscrimination || regexp.test(item.data[seriesIndex]))
                &&
                (!showControllersOnly || !info.supportsControllersDiscrimination || item.isController)){
            if(item.data.length > 0) {
                var newRow = tBody.insertRow(-1);
                for(var col=0; col < item.data.length; col++){
                    var cell = newRow.insertCell(-1);
                    cell.innerHTML = formatter ? formatter(col, item.data[col]) : item.data[col];
                }
            }
        }
    }

    // Add support of columns sort
    table.tablesorter({sortList : defaultSorts});
}

$(document).ready(function() {

    // Customize table sorter default options
    $.extend( $.tablesorter.defaults, {
        theme: 'blue',
        cssInfoBlock: "tablesorter-no-sort",
        widthFixed: true,
        widgets: ['zebra']
    });

    var data = {"OkPercent": 99.89528795811518, "KoPercent": 0.10471204188481675};
    var dataset = [
        {
            "label" : "FAIL",
            "data" : data.KoPercent,
            "color" : "#FF6347"
        },
        {
            "label" : "PASS",
            "data" : data.OkPercent,
            "color" : "#9ACD32"
        }];
    $.plot($("#flot-requests-summary"), dataset, {
        series : {
            pie : {
                show : true,
                radius : 1,
                label : {
                    show : true,
                    radius : 3 / 4,
                    formatter : function(label, series) {
                        return '<div style="font-size:8pt;text-align:center;padding:2px;color:white;">'
                            + label
                            + '<br/>'
                            + Math.round10(series.percent, -2)
                            + '%</div>';
                    },
                    background : {
                        opacity : 0.5,
                        color : '#000'
                    }
                }
            }
        },
        legend : {
            show : true
        }
    });

    // Creates APDEX table
    createTable($("#apdexTable"), {"supportsControllersDiscrimination": true, "overall": {"data": [0.9969749854566609, 500, 1500, "Total"], "isController": false}, "titles": ["Apdex", "T (Toleration threshold)", "F (Frustration threshold)", "Label"], "items": [{"data": [1.0, 500, 1500, "Hesap aç - Transfer A (PREMIUM 10000 TL)"], "isController": false}, {"data": [0.99, 500, 1500, "POST transfer A -> B"], "isController": false}, {"data": [1.0, 500, 1500, "GET hesapA son bakiye"], "isController": false}, {"data": [0.0, 500, 1500, "GET hesapB son bakiye"], "isController": false}, {"data": [1.0, 500, 1500, "Hesap aç - Transfer B (PREMIUM 10000 TL)"], "isController": false}, {"data": [0.9961922268907563, 500, 1500, "POST deposit 10 TL"], "isController": false}, {"data": [0.0, 500, 1500, "GET hesapYuk son bakiye"], "isController": false}, {"data": [1.0, 500, 1500, "GET bakiye"], "isController": false}, {"data": [0.992, 500, 1500, "POST transfer B -> A"], "isController": false}, {"data": [0.5, 500, 1500, "Hesap aç - Yük (STANDARD 0 TL)"], "isController": false}]}, function(index, item){
        switch(index){
            case 0:
                item = item.toFixed(3);
                break;
            case 1:
            case 2:
                item = formatDuration(item);
                break;
        }
        return item;
    }, [[0, 0]], 3);

    // Create statistics table
    createTable($("#statisticsTable"), {"supportsControllersDiscrimination": true, "overall": {"data": ["Total", 8595, 9, 0.10471204188481675, 162.79418266433933, 145, 726, 157.0, 173.0, 182.0, 272.03999999999905, 113.6483841963294, 98.34808722463902, 24.05707769443857], "isController": false}, "titles": ["Label", "#Samples", "FAIL", "Error %", "Average", "Min", "Max", "Median", "90th pct", "95th pct", "99th pct", "Transactions/s", "Received", "Sent"], "items": [{"data": ["Hesap aç - Transfer A (PREMIUM 10000 TL)", 1, 0, 0.0, 415.0, 415, 415, 415.0, 415.0, 415.0, 415.0, 2.4096385542168677, 2.15785015060241, 0.6518260542168675], "isController": false}, {"data": ["POST transfer A -> B", 500, 3, 0.6, 170.52399999999994, 147, 587, 159.0, 178.0, 195.95, 484.96000000000004, 38.64584943577059, 29.859051341010975, 10.378524018395424], "isController": false}, {"data": ["GET hesapA son bakiye", 1, 0, 0.0, 177.0, 177, 177, 177.0, 177.0, 177.0, 177.0, 5.649717514124294, 4.982123940677966, 1.0372528248587571], "isController": false}, {"data": ["GET hesapB son bakiye", 1, 1, 100.0, 171.0, 171, 171, 171.0, 171.0, 171.0, 171.0, 5.847953216374268, 5.151224415204678, 1.0736476608187133], "isController": false}, {"data": ["Hesap aç - Transfer B (PREMIUM 10000 TL)", 1, 0, 0.0, 422.0, 422, 422, 422.0, 422.0, 422.0, 422.0, 2.3696682464454977, 2.108171652843602, 0.6410137736966824], "isController": false}, {"data": ["POST deposit 10 TL", 3808, 0, 0.0, 165.33088235294088, 145, 638, 158.0, 175.0, 187.0, 374.5499999999993, 63.569437256898645, 55.87113554934645, 14.278291571373721], "isController": false}, {"data": ["GET hesapYuk son bakiye", 1, 1, 100.0, 225.0, 225, 225, 225.0, 225.0, 225.0, 225.0, 4.444444444444445, 3.9019097222222223, 0.8159722222222222], "isController": false}, {"data": ["GET bakiye", 3781, 0, 0.0, 159.2591906902933, 145, 419, 157.0, 170.0, 179.0, 204.0, 63.78205128205128, 55.886293068910255, 11.709985977564102], "isController": false}, {"data": ["POST transfer B -> A", 500, 4, 0.8, 160.15799999999987, 147, 273, 158.0, 173.0, 180.0, 195.93000000000006, 39.13587977457733, 30.24851895154978, 10.510123962899186], "isController": false}, {"data": ["Hesap aç - Yük (STANDARD 0 TL)", 1, 0, 0.0, 726.0, 726, 726, 726.0, 726.0, 726.0, 726.0, 1.3774104683195594, 1.2173403064738293, 0.36049414600550966], "isController": false}]}, function(index, item){
        switch(index){
            // Errors pct
            case 3:
                item = item.toFixed(2) + '%';
                break;
            // Mean
            case 4:
            // Mean
            case 7:
            // Median
            case 8:
            // Percentile 1
            case 9:
            // Percentile 2
            case 10:
            // Percentile 3
            case 11:
            // Throughput
            case 12:
            // Kbytes/s
            case 13:
            // Sent Kbytes/s
                item = item.toFixed(2);
                break;
        }
        return item;
    }, [[0, 0]], 0, summaryTableHeader);

    // Create error table
    createTable($("#errorsTable"), {"supportsControllersDiscrimination": false, "titles": ["Type of error", "Number of errors", "% in errors", "% in all samples"], "items": [{"data": ["500/Internal Server Error", 7, 77.77777777777777, 0.08144269924374636], "isController": false}, {"data": ["TUTARLILIK-YATIRMA basarili=3808 beklenen=38080.00 gercek=34290.00 fark=3790.00 -&gt; KAYIP GUNCELLEME (G-5 / H-15)", 1, 11.11111111111111, 0.011634671320535195], "isController": false}, {"data": ["TUTARLILIK-TRANSFER A-&gt;B=497 B-&gt;A=496 A=10003.00 (beklenen 9999.00) B=9995.00 toplam=19998.00 (beklenen 20000.00) -&gt; TUTARSIZLIK (G-5 / H-15)", 1, 11.11111111111111, 0.011634671320535195], "isController": false}]}, function(index, item){
        switch(index){
            case 2:
            case 3:
                item = item.toFixed(2) + '%';
                break;
        }
        return item;
    }, [[1, 1]]);

        // Create top5 errors by sampler
    createTable($("#top5ErrorsBySamplerTable"), {"supportsControllersDiscrimination": false, "overall": {"data": ["Total", 8595, 9, "500/Internal Server Error", 7, "TUTARLILIK-YATIRMA basarili=3808 beklenen=38080.00 gercek=34290.00 fark=3790.00 -&gt; KAYIP GUNCELLEME (G-5 / H-15)", 1, "TUTARLILIK-TRANSFER A-&gt;B=497 B-&gt;A=496 A=10003.00 (beklenen 9999.00) B=9995.00 toplam=19998.00 (beklenen 20000.00) -&gt; TUTARSIZLIK (G-5 / H-15)", 1, "", "", "", ""], "isController": false}, "titles": ["Sample", "#Samples", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors"], "items": [{"data": [], "isController": false}, {"data": ["POST transfer A -> B", 500, 3, "500/Internal Server Error", 3, "", "", "", "", "", "", "", ""], "isController": false}, {"data": [], "isController": false}, {"data": ["GET hesapB son bakiye", 1, 1, "TUTARLILIK-TRANSFER A-&gt;B=497 B-&gt;A=496 A=10003.00 (beklenen 9999.00) B=9995.00 toplam=19998.00 (beklenen 20000.00) -&gt; TUTARSIZLIK (G-5 / H-15)", 1, "", "", "", "", "", "", "", ""], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": ["GET hesapYuk son bakiye", 1, 1, "TUTARLILIK-YATIRMA basarili=3808 beklenen=38080.00 gercek=34290.00 fark=3790.00 -&gt; KAYIP GUNCELLEME (G-5 / H-15)", 1, "", "", "", "", "", "", "", ""], "isController": false}, {"data": [], "isController": false}, {"data": ["POST transfer B -> A", 500, 4, "500/Internal Server Error", 4, "", "", "", "", "", "", "", ""], "isController": false}, {"data": [], "isController": false}]}, function(index, item){
        return item;
    }, [[0, 0]], 0);

});
