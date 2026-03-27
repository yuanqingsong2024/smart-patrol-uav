FROM node:22-alpine AS build
WORKDIR /app

# 先复制依赖清单，最大化利用 Docker 层缓存。
COPY package.json package-lock.json* ./

# 使用 npm ci 保证容器内依赖安装结果可重复。
RUN npm ci

# 再复制业务代码，避免源码改动导致依赖层失效。
COPY . .
RUN npm run build

FROM nginx:1.27-alpine

# 仅复制构建产物，运行镜像保持最小化，便于排障。
COPY --from=build /app/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
