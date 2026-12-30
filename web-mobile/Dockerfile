# 手机 Web 端：Nuxt SSR 构建 → Node 运行 .output
FROM node:20-alpine AS build
WORKDIR /build
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build

FROM node:20-alpine
WORKDIR /app
ENV NODE_ENV=production \
    NITRO_HOST=0.0.0.0 \
    NITRO_PORT=3100 \
    TZ=Asia/Shanghai
COPY --from=build /build/.output ./.output
EXPOSE 3100
CMD ["node", ".output/server/index.mjs"]