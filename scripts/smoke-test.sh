#!/usr/bin/env bash
# Full test through the gateway only (http://localhost:8080).
# Usage (from the repo root, after "docker compose up --build -d"):  bash scripts/smoke-test.sh
# Add --no-503 to skip the part that stops product-service.
set -u
G=${GATEWAY_URL:-http://localhost:8080}
J="Content-Type: application/json"
PASS=0; FAIL=0
RUN_503=true; [ "${1:-}" = "--no-503" ] && RUN_503=false

# call <title> <expected status> <curl args...> : prints the response, checks the status
call() {
  local title=$1 expected=$2; shift 2
  local out code
  out=$(curl -s -w $'\n%{http_code}' "$@")
  code=${out##*$'\n'}; BODY=${out%$'\n'*}
  if [ "$code" = "$expected" ]; then PASS=$((PASS+1)); mark="OK  "; else FAIL=$((FAIL+1)); mark="FAIL"; fi
  printf '\n[%s] %s -> HTTP %s (expected %s)\n%s\n' "$mark" "$title" "$code" "$expected" "$BODY"
}
id_of() { sed -E 's/^\{"id":([0-9]+).*/\1/' <<<"$BODY"; }
field() { sed -E "s/.*\"$1\":\"?([^,\"}]*)\"?.*/\1/" <<<"$BODY"; }

echo "===== a. list products and customers"
call "GET /api/products" 200 "$G/api/products"
call "GET /api/customers" 200 "$G/api/customers"

echo; echo "===== b. create a customer and a product"
SUFFIX=$RANDOM
call "POST /api/customers" 201 -X POST "$G/api/customers" -H "$J" \
  -d "{\"firstName\":\"Sami\",\"lastName\":\"Jlassi\",\"email\":\"sami.jlassi.$SUFFIX@gmail.com\",\"phone\":\"20111222\",\"address\":\"Bizerte\"}"
CUSTOMER_ID=$(id_of)
call "POST /api/products" 201 -X POST "$G/api/products" -H "$J" \
  -d "{\"name\":\"Webcam $SUFFIX\",\"description\":\"HD 1080p webcam\",\"price\":79.000,\"stock\":10}"
PRODUCT_ID=$(id_of)

echo; echo "===== c. order 2 x new product + 1 x Mouse (id 2) for that customer"
call "GET /api/products/2 (Mouse stock before)" 200 "$G/api/products/2"
MOUSE_BEFORE=$(field stock)
call "POST /api/orders" 201 -X POST "$G/api/orders" -H "$J" \
  -d "{\"customerId\":$CUSTOMER_ID,\"items\":[{\"productId\":$PRODUCT_ID,\"quantity\":2},{\"productId\":2,\"quantity\":1}]}"
ORDER_ID=$(id_of); TOTAL=$(field totalAmount)
echo "   total = $TOTAL (expected 2 x 79.000 + 35.500 = 193.500)"
[ "$TOTAL" = "193.500" ] && PASS=$((PASS+1)) || { FAIL=$((FAIL+1)); echo "   FAIL: wrong total"; }
call "GET /api/products/$PRODUCT_ID (stock 10 -> 8)" 200 "$G/api/products/$PRODUCT_ID"
[ "$(field stock)" = "8" ] && PASS=$((PASS+1)) || { FAIL=$((FAIL+1)); echo "   FAIL: stock not decreased"; }
call "GET /api/products/2 (Mouse stock $MOUSE_BEFORE -> $((MOUSE_BEFORE-1)))" 200 "$G/api/products/2"
[ "$(field stock)" = "$((MOUSE_BEFORE-1))" ] && PASS=$((PASS+1)) || { FAIL=$((FAIL+1)); echo "   FAIL: mouse stock not decreased"; }

echo; echo "===== d. read the order"
call "GET /api/orders/$ORDER_ID" 200 "$G/api/orders/$ORDER_ID"
call "GET /api/orders/customer/$CUSTOMER_ID" 200 "$G/api/orders/customer/$CUSTOMER_ID"

echo; echo "===== e. 400 Bad Request"
call "product with negative price" 400 -X POST "$G/api/products" -H "$J" -d '{"name":"Broken","price":-5,"stock":1}'
call "order with empty items" 400 -X POST "$G/api/orders" -H "$J" -d "{\"customerId\":$CUSTOMER_ID,\"items\":[]}"

echo; echo "===== f. 404 Not Found"
call "GET /api/orders/999" 404 "$G/api/orders/999"
call "order for unknown customer 999" 404 -X POST "$G/api/orders" -H "$J" -d '{"customerId":999,"items":[{"productId":1,"quantity":1}]}'
call "order with unknown product 999" 404 -X POST "$G/api/orders" -H "$J" -d "{\"customerId\":$CUSTOMER_ID,\"items\":[{\"productId\":999,\"quantity\":1}]}"

echo; echo "===== g. 409 Conflict"
call "customer with an existing email" 409 -X POST "$G/api/customers" -H "$J" -d '{"firstName":"Copy","lastName":"Cat","email":"amine.bensalah@gmail.com"}'
call "order more than the stock (Monitor, id 4)" 409 -X POST "$G/api/orders" -H "$J" -d "{\"customerId\":$CUSTOMER_ID,\"items\":[{\"productId\":4,\"quantity\":500}]}"
call "order the product with stock 0 (USB-C Hub, id 5)" 409 -X POST "$G/api/orders" -H "$J" -d "{\"customerId\":$CUSTOMER_ID,\"items\":[{\"productId\":5,\"quantity\":1}]}"
call "cancel order $ORDER_ID" 200 -X PATCH "$G/api/orders/$ORDER_ID/cancel"
call "cancel order $ORDER_ID again" 409 -X PATCH "$G/api/orders/$ORDER_ID/cancel"

if $RUN_503; then
  echo; echo "===== h. 503 Service Unavailable (docker compose stop product-service)"
  docker compose stop product-service
  call "create an order while product-service is down (503 from order-service)" 503 -X POST "$G/api/orders" -H "$J" -d "{\"customerId\":$CUSTOMER_ID,\"items\":[{\"productId\":1,\"quantity\":1}]}"
  call "GET /api/products while product-service is down (503 from the gateway)" 503 "$G/api/products"
  docker compose start product-service
  echo "   waiting for product-service to be healthy again..."
  for i in $(seq 1 60); do curl -s -o /dev/null -w '%{http_code}' "$G/api/products" | grep -q 200 && break; sleep 2; done
  call "GET /api/products after restart (back again)" 200 "$G/api/products"
fi

echo; echo "===== RESULT: $PASS passed, $FAIL failed"
[ "$FAIL" -eq 0 ]
